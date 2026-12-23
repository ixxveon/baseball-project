import traceback
from datetime import date, datetime, timedelta
from zoneinfo import ZoneInfo

from apscheduler.events import EVENT_JOB_ERROR
from apscheduler.schedulers.background import BackgroundScheduler

from core.config import settings
from service.preprocessor.stat_preprocessor import DatabaseSaver, run_daily_update
from service.services.prediction_service import PredictionService

KST = ZoneInfo("Asia/Seoul")


STARTUP_RUN_DELAY_SECONDS = 30
PRECOMPUTE_RETRY_INTERVAL_HOURS = 2


def _precompute_predictions() -> None:

    service = PredictionService()
    games = service.get_upcoming_games()
    print(f"[스케줄러] 사전계산 대상 경기 {len(games)}건")

    success = 0
    failures: list[Exception] = []
    for g in games:
        try:
            service.generate_and_save(game_id=g.gameId)
            success += 1
        except Exception as e:  # noqa: BLE001
            failures.append(e)
            print(f"[스케줄러] game_id={g.gameId} 사전계산 실패:\n{traceback.format_exc()}")

    print(f"[스케줄러] 사전계산 완료 - 성공 {success}건, 실패 {len(failures)}건")

    if failures:
        raise RuntimeError(
            f"경기 사전계산 {len(failures)}건 실패 (대상 {len(games)}건 중) - "
            "실패한 경기는 다음 배치에서 자동으로 재시도됩니다"
        ) from failures[0]


def _pending_run_dates(db_saver: DatabaseSaver, target_date: date) -> list[date]:
    last_run = db_saver.get_last_run_date()
    if last_run is None:
        return [target_date]
    if last_run >= target_date:
        return []

    dates: list[date] = []
    d = last_run + timedelta(days=1)
    while d <= target_date:
        dates.append(d)
        d += timedelta(days=1)
    return dates


def run_daily_batch_job() -> None:
    target_date = datetime.now(tz=KST).date() - timedelta(days=1)
    db_config = settings.db_config()
    db_saver = DatabaseSaver(db_config, dry_run=False)

    lock_conn = db_saver.try_acquire_daily_batch_lock()
    if lock_conn is None:
        print("[스케줄러] 다른 프로세스가 이미 배치를 실행 중 - 스킵")
        return

    try:
        pending_dates = _pending_run_dates(db_saver, target_date)
        if not pending_dates:
            print(f"[스케줄러] {target_date} 배치는 이미 실행됨 - 통계 갱신은 스킵")

        for run_date in pending_dates:
            print(f"[스케줄러] {run_date} 배치 실행 시작")
            try:
                run_daily_update(dataset_dir="dataset", db_config=db_config, dry_run=False, today=run_date)
                db_saver.record_run(run_date)
                print(f"[스케줄러] {run_date} 배치 실행 완료")
            except Exception as e:
                print(f"[스케줄러] {run_date} 배치 실행 중 오류 발생:\n{traceback.format_exc()}")
                raise RuntimeError(
                    f"{run_date} 배치 실행 실패 - 다음 스케줄에서 이 날짜부터 재시도됩니다"
                ) from e


        _precompute_predictions()
    finally:
        DatabaseSaver.release_daily_batch_lock(lock_conn)


def run_precompute_retry_job() -> None:
    """저장되지 않은 경기만 다시 사전계산한다. 이미 저장된 경기는 generate_and_save가 건너뛴다."""
    target_date = datetime.now(tz=KST).date() - timedelta(days=1)
    db_saver = DatabaseSaver(settings.db_config(), dry_run=False)

    lock_conn = db_saver.try_acquire_daily_batch_lock()
    if lock_conn is None:
        print("[스케줄러] 일일 배치 실행 중 - 사전계산 재시도 스킵")
        return

    try:
        last_run = db_saver.get_last_run_date()
        if last_run is None or last_run < target_date:
            print("[스케줄러] 오늘 통계 갱신이 아직 끝나지 않음 - 사전계산 재시도 스킵")
            return
        _precompute_predictions()
    finally:
        DatabaseSaver.release_daily_batch_lock(lock_conn)


def _log_job_error(event) -> None:
    print(f"[스케줄러] job={event.job_id} 실행 실패: {event.exception}")


def start_scheduler() -> BackgroundScheduler:
    scheduler = BackgroundScheduler(timezone=KST)
    scheduler.add_listener(_log_job_error, EVENT_JOB_ERROR)
    scheduler.add_job(
        run_daily_batch_job,
        "cron",
        hour=0,
        minute=0,
        id="daily_update",
        next_run_time=datetime.now(tz=KST) + timedelta(seconds=STARTUP_RUN_DELAY_SECONDS),
        misfire_grace_time=3600,
        coalesce=True,
        max_instances=1,
    )
    scheduler.add_job(
        run_precompute_retry_job,
        "interval",
        hours=PRECOMPUTE_RETRY_INTERVAL_HOURS,
        id="precompute_retry",
        misfire_grace_time=3600,
        coalesce=True,
        max_instances=1,
    )
    scheduler.start()
    return scheduler
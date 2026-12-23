from datetime import date, datetime, timedelta
from unittest.mock import MagicMock

import pytest

import core.scheduler as sched


@pytest.fixture
def env(monkeypatch):
    """DB/LLM/통계 배치를 전부 가짜로 바꾼다."""
    saver_cls = MagicMock()
    saver_cls.return_value.try_acquire_daily_batch_lock.return_value = object()

    monkeypatch.setattr(sched, "DatabaseSaver", saver_cls)
    monkeypatch.setattr(sched, "settings", MagicMock())
    monkeypatch.setattr(sched, "run_daily_update", MagicMock())
    monkeypatch.setattr(sched, "_precompute_predictions", MagicMock())
    return saver_cls


def test_pending이_비어도_사전계산은_실행된다(env, monkeypatch):
    monkeypatch.setattr(sched, "_pending_run_dates", lambda *_: [])

    sched.run_daily_batch_job()

    sched.run_daily_update.assert_not_called()
    sched._precompute_predictions.assert_called_once()
    env.release_daily_batch_lock.assert_called_once()


def test_밀린_날짜를_순서대로_실행하고_사전계산(env, monkeypatch):
    days = [date(2026, 11, 1), date(2026, 11, 2)]
    monkeypatch.setattr(sched, "_pending_run_dates", lambda *_: days)

    sched.run_daily_batch_job()

    assert sched.run_daily_update.call_count == 2
    assert env.return_value.record_run.call_count == 2
    sched._precompute_predictions.assert_called_once()


def test_통계_배치_실패시_사전계산_안하고_락_해제(env, monkeypatch):
    monkeypatch.setattr(sched, "_pending_run_dates", lambda *_: [date(2026, 11, 1)])
    sched.run_daily_update.side_effect = Exception("boom")

    with pytest.raises(RuntimeError):
        sched.run_daily_batch_job()

    sched._precompute_predictions.assert_not_called()
    env.release_daily_batch_lock.assert_called_once()


def test_다른_프로세스가_락_보유시_스킵(env):
    env.return_value.try_acquire_daily_batch_lock.return_value = None

    sched.run_daily_batch_job()

    sched._precompute_predictions.assert_not_called()


def _yesterday() -> date:
    return datetime.now(tz=sched.KST).date() - timedelta(days=1)


def test_재시도_통계갱신이_끝났으면_사전계산_실행(env):
    env.return_value.get_last_run_date.return_value = _yesterday()

    sched.run_precompute_retry_job()

    sched._precompute_predictions.assert_called_once()
    sched.run_daily_update.assert_not_called()
    env.release_daily_batch_lock.assert_called_once()


def test_재시도_통계갱신_전이면_스킵하고_락_해제(env):
    env.return_value.get_last_run_date.return_value = _yesterday() - timedelta(days=1)

    sched.run_precompute_retry_job()

    sched._precompute_predictions.assert_not_called()
    env.release_daily_batch_lock.assert_called_once()


def test_재시도_배치_기록이_없으면_스킵(env):
    env.return_value.get_last_run_date.return_value = None

    sched.run_precompute_retry_job()

    sched._precompute_predictions.assert_not_called()
    env.release_daily_batch_lock.assert_called_once()


def test_재시도_다른_프로세스가_락_보유시_스킵(env):
    env.return_value.try_acquire_daily_batch_lock.return_value = None

    sched.run_precompute_retry_job()

    sched._precompute_predictions.assert_not_called()
    env.release_daily_batch_lock.assert_not_called()


def test_start_scheduler_시작시_1회_실행_등록(monkeypatch):
    scheduler_cls = MagicMock()
    monkeypatch.setattr(sched, "BackgroundScheduler", scheduler_cls)

    before = datetime.now(tz=sched.KST)
    sched.start_scheduler()

    calls = scheduler_cls.return_value.add_job.call_args_list
    daily = next(c.kwargs for c in calls if c.kwargs.get("id") == "daily_update")
    assert before < daily["next_run_time"] <= before + timedelta(seconds=sched.STARTUP_RUN_DELAY_SECONDS + 5)
    assert daily["misfire_grace_time"] == 3600
    assert daily["coalesce"] is True
    assert daily["max_instances"] == 1
    scheduler_cls.return_value.start.assert_called_once()


def test_start_scheduler_사전계산_재시도_2시간_간격_등록(monkeypatch):
    scheduler_cls = MagicMock()
    monkeypatch.setattr(sched, "BackgroundScheduler", scheduler_cls)

    sched.start_scheduler()

    calls = scheduler_cls.return_value.add_job.call_args_list
    retry = next(c for c in calls if c.kwargs.get("id") == "precompute_retry")
    assert retry.args[0] is sched.run_precompute_retry_job
    assert retry.args[1] == "interval"
    assert retry.kwargs["hours"] == sched.PRECOMPUTE_RETRY_INTERVAL_HOURS == 2
    assert retry.kwargs["coalesce"] is True
    assert retry.kwargs["max_instances"] == 1
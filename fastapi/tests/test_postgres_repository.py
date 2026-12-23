"""PostgresPredictionRepository 단위 테스트.

서비스 테스트는 가짜 저장소를 쓰기 때문에, 실제 저장소 구현에서 빠진 컬럼이나 파라미터는 여기서만 잡힌다.
DB 없이 돌 수 있도록 연결과 커서를 가짜로 바꾼다.
"""
import inspect
import json
from datetime import datetime, timezone

from service.preprocessor import postgres_repository as repo_module
from service.preprocessor.postgres_repository import PostgresPredictionRepository


class FakeCursor:
    def __init__(self, row=None):
        self.row = row
        self.executed = []

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        return False

    def execute(self, sql, params=None):
        self.executed.append((sql, params))

    def fetchone(self):
        return self.row


class FakeConnection:
    def __init__(self, cursor):
        self._cursor = cursor

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        return False

    def cursor(self, cursor_factory=None):
        return self._cursor


def make_repository(cursor):
    repository = PostgresPredictionRepository()
    repository._connect = lambda: FakeConnection(cursor)
    return repository


def fix_now(monkeypatch, year, month, day, hour, minute):
    """저장소가 보는 '지금'을 KST 기준 고정 시각으로 바꾼다."""

    class FixedDatetime(datetime):
        @classmethod
        def now(cls, tz=None):
            return datetime(year, month, day, hour, minute, tzinfo=tz)

    monkeypatch.setattr(repo_module, "datetime", FixedDatetime)


def cached_row(created_at):
    return {
        "result_json": {"homeWinProb": 50.0},
        "matchup_json": {"gameId": 1},
        "recommendation_score": 55,
        "home_win_prob": 50.0,
        "weather_adjustment": 0,
        "created_at": created_at,
    }


# ---------- 저장 ----------

def test_save_prediction_writes_matchup_json():
    cursor = FakeCursor()

    make_repository(cursor).save_prediction(
        game_id=1,
        home_win_prob=51.0,
        result_json={"homeWinProb": 51.0},
        recommendation_score=55,
        weather_adjustment=0,
        matchup_json={"gameId": 1},
    )

    sql, params = cursor.executed[0]
    assert "matchup_json" in sql
    assert len(params) == 6
    assert json.loads(params[5]) == {"gameId": 1}


def test_save_prediction_signature_matches_service_protocol():
    from service.services.prediction_service import PredictionRepository

    protocol = list(inspect.signature(PredictionRepository.save_prediction).parameters)
    implementation = list(inspect.signature(PostgresPredictionRepository.save_prediction).parameters)

    assert protocol == implementation


# ---------- 조회 ----------

def test_cached_prediction_returns_matchup_json(monkeypatch):
    fix_now(monkeypatch, 2026, 12, 10, 12, 0)
    cursor = FakeCursor(cached_row(datetime(2026, 12, 10, 1, 0, tzinfo=timezone.utc)))  # KST 10:00

    cached = make_repository(cursor).get_cached_prediction(1)

    assert cached["matchup_json"] == {"gameId": 1}
    assert cached["recommendation_score"] == 55


def test_cached_prediction_query_skips_rows_without_matchup_json():
    cursor = FakeCursor(row=None)

    assert make_repository(cursor).get_cached_prediction(1) is None

    sql, _ = cursor.executed[0]
    assert "matchup_json IS NOT NULL" in sql


def test_cache_hit_for_analysis_saved_after_midnight_kst(monkeypatch):
    # 지금 KST 2026-12-10 00:30. 00:15 KST(= UTC 12-09 15:15)에 만든 분석은 오늘 것이다.
    fix_now(monkeypatch, 2026, 12, 10, 0, 30)
    cursor = FakeCursor(cached_row(datetime(2026, 12, 9, 15, 15, tzinfo=timezone.utc)))

    assert make_repository(cursor).get_cached_prediction(1) is not None


def test_cache_miss_for_analysis_saved_yesterday_kst(monkeypatch):
    # 지금 KST 2026-12-10 00:30. 어제 23:00 KST(= UTC 12-09 14:00)에 만든 분석은 어제 것이다.
    fix_now(monkeypatch, 2026, 12, 10, 0, 30)
    cursor = FakeCursor(cached_row(datetime(2026, 12, 9, 14, 0, tzinfo=timezone.utc)))

    assert make_repository(cursor).get_cached_prediction(1) is None


def test_upcoming_games_query_compares_created_at_in_kst():
    class ListCursor(FakeCursor):
        def fetchall(self):
            return []

    cursor = ListCursor()

    make_repository(cursor).get_upcoming_games()

    sql, _ = cursor.executed[0]
    assert "AT TIME ZONE 'Asia/Seoul'" in sql
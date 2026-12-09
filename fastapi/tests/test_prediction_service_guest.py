from datetime import date

import pytest

from core.llm_service import LLMGenerationError
from service.schemas.prediction_schema import (
    HeadToHeadSchema,
    HitterStatSchema,
    PitcherStatSchema,
    PreprocessedMatchupSchema,
    TeamStatSchema,
    WinPredictionResultSchema,
    WinPredictionSummarySchema,
)
from service.services.prediction_service import (
    PredictionNotReadyError,
    PredictionService,
)


def _llm_result() -> WinPredictionResultSchema:
    return WinPredictionResultSchema(
        homeWinProb=50.0,
        scorePredict="3:2",
        summary=WinPredictionSummarySchema(
            pitcherComparison="a", battingComparison="b", homeAdvantage="c",
            headToHead="d", keyPlayer="e", weatherComment="f",
        ),
    )


def _matchup() -> PreprocessedMatchupSchema:
    team = TeamStatSchema(
        pitcher=PitcherStatSchema(name="투수", ip=100.0, era=4.2),
        hitters=[HitterStatSchema(name="타자", pa=500, wrc=105.0)],
    )
    return PreprocessedMatchupSchema(
        gameId=1,
        homeTeam=team,
        awayTeam=team,
        headToHead=HeadToHeadSchema(homeWins=3, awayWins=2),
        keyPlayers=[],
    )


def _raw_stats() -> dict:
    hitters = [{
        "name": "타자", "hitter_pa": 500, "hitter_wrc": 105.0,
        "hitter_recent10_pa": 40, "hitter_recent10_wrc": 8.4,
    }]
    pitcher = {
        "name": "투수", "pitcher_ip": 100.0, "pitcher_era": 4.2,
        "pitcher_recent10_ip": 30.0, "pitcher_recent10_earned_runs": 14.0,
    }
    return {
        "match_date": date(2026, 12, 10),
        "stadium_latitude": 37.5,
        "stadium_longitude": 127.0,
        "home_hitters": hitters,
        "away_hitters": hitters,
        "home_pitcher": pitcher,
        "away_pitcher": pitcher,
        "head_to_head": {"homeWins": 3, "awayWins": 2},
    }


def _cached() -> dict:
    return {
        "result_json": _llm_result().model_dump(),
        "matchup_json": _matchup().model_dump(),
        "recommendation_score": 55,
        "home_win_prob": 50.0,
        "weather_adjustment": 0,
    }


class FakeRepository:
    def __init__(self, cached=None):
        self.cached = cached
        self.matchup_requests = 0
        self.saved = []

    def get_cached_prediction(self, game_id):
        return self.cached

    def get_matchup_stats(self, game_id):
        self.matchup_requests += 1
        return _raw_stats()

    def save_prediction(self, **kwargs):
        self.saved.append(kwargs)


class FakeLLM:
    def __init__(self, error=None):
        self.error = error
        self.calls = 0

    def generate_win_summary(self, system_prompt, user_prompt):
        self.calls += 1
        if self.error:
            raise self.error
        return _llm_result()


class FakeWeather:
    def get_forecast(self, lat, lon, target_date):
        return None  # 예보 없음 -> not_ready 경로


def make_service(repository, llm):
    return PredictionService(repository=repository, llm_service=llm, weather_service=FakeWeather())


# ---------- predict: 조회 전용 ----------

def test_predict_without_saved_analysis_raises_not_ready_without_any_work():
    repository, llm = FakeRepository(cached=None), FakeLLM()

    with pytest.raises(PredictionNotReadyError):
        make_service(repository, llm).predict(game_id=1)

    assert repository.matchup_requests == 0
    assert llm.calls == 0


def test_predict_returns_saved_analysis_without_preprocessing_or_llm():
    repository, llm = FakeRepository(cached=_cached()), FakeLLM()

    result = make_service(repository, llm).predict(game_id=1)

    assert result.gameId == 1
    assert result.recommendationScore == 55
    assert result.result.scorePredict == "3:2"
    assert result.preprocessedMatchup.headToHead.homeWins == 3
    assert repository.matchup_requests == 0
    assert llm.calls == 0


# ---------- generate_and_save: 배치 전용 ----------

def test_generate_and_save_skips_when_already_saved():
    repository, llm = FakeRepository(cached=_cached()), FakeLLM()

    make_service(repository, llm).generate_and_save(game_id=1)

    assert repository.matchup_requests == 0
    assert llm.calls == 0
    assert repository.saved == []


def test_generate_and_save_calls_llm_once_and_saves_matchup():
    repository, llm = FakeRepository(cached=None), FakeLLM()

    make_service(repository, llm).generate_and_save(game_id=1)

    assert llm.calls == 1
    assert len(repository.saved) == 1
    saved = repository.saved[0]
    assert saved["game_id"] == 1
    assert saved["matchup_json"]["gameId"] == 1
    assert saved["home_win_prob"] == saved["result_json"]["homeWinProb"]


def test_generate_and_save_propagates_llm_failure_and_saves_nothing():
    repository = FakeRepository(cached=None)
    llm = FakeLLM(error=LLMGenerationError("boom"))

    with pytest.raises(LLMGenerationError):
        make_service(repository, llm).generate_and_save(game_id=1)

    assert repository.saved == []
import React, { useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMyInfo } from '../hooks/useMyInfo';
import { KBO_TEAMS } from '../constants/teams';
import axiosInstance from '../api/axiosInstance';
import { UserStats, GameRecord } from '../types';
import axios from 'axios';

// 백엔드 GET /attendances/me 가 내려주는 직관 기록 1건
interface AttendanceItem {
    attendanceId: number;
    matchDate: string; // 'YYYY-MM-DD'
    homeTeamName: string; // 짧은 이름 (예: 'LG')
    awayTeamName: string;
    stadiumName: string;
    homeScore: number | null;
    awayScore: number | null;
    gameStatus: string;
    verifyMethod: GameRecord['verifyMethod'];
}

const HISTORY_LIMIT = 8;

const toShortTeamName = (fullName: string): string => fullName.split(' ')[0];

const toFullTeamName = (shortName: string): string =>
    KBO_TEAMS.find((team) => toShortTeamName(team.name) === shortName)?.name ?? shortName;

// 내 응원팀이 뛰지 않은 경기는 승패를 판단할 수 없어서 'NONE'(-)으로 표시한다.
type RecordResult = GameRecord['result'] | 'NONE';

interface HistoryRecord extends Omit<GameRecord, 'result'> {
    result: RecordResult;
}

const RESULT_LABEL: Record<RecordResult, string> = {
    WIN: '승',
    LOSE: '패',
    DRAW: '무',
    CANCELED: '취소',
    NONE: '-',
};

const RESULT_CLASS: Record<RecordResult, string> = {
    WIN: 'win',
    LOSE: 'lose',
    DRAW: 'draw',
    CANCELED: 'canceled',
    NONE: 'none',
};

// 내 응원팀 기준으로 상대팀/승패를 계산한다.
// 응원팀이 뛰지 않은 경기는 '홈팀 vs 원정팀'으로 보여주고, 결과는 '-'로 두며 승률 계산에서 제외한다.
const toGameRecord = (item: AttendanceItem, myTeam: string | null): HistoryRecord => {
    const base = {
        id: item.attendanceId,
        date: item.matchDate.replace(/-/g, '.'),
        stadium: item.stadiumName,
        verifyMethod: item.verifyMethod,
    };

    const isMyGame = myTeam !== null && (item.homeTeamName === myTeam || item.awayTeamName === myTeam);
    if (!isMyGame) {
        return {
            ...base,
            opponent: `${toFullTeamName(item.homeTeamName)} vs ${toFullTeamName(item.awayTeamName)}`,
            result: 'NONE',
        };
    }

    const isHome = item.homeTeamName === myTeam;
    const myScore = isHome ? item.homeScore : item.awayScore;
    const opponentScore = isHome ? item.awayScore : item.homeScore;
    const opponent = isHome ? item.awayTeamName : item.homeTeamName;

    let result: RecordResult;
    if (item.gameStatus === 'CANCELED' || myScore === null || opponentScore === null) {
        result = 'CANCELED';
    } else if (myScore > opponentScore) {
        result = 'WIN';
    } else if (myScore < opponentScore) {
        result = 'LOSE';
    } else {
        result = 'DRAW';
    }

    return {
        ...base,
        // 홈 경기는 'vs', 원정 경기는 '@'
        opponent: `${isHome ? 'vs' : '@'} ${toFullTeamName(opponent)}`,
        result,
    };
};

export default function MyPage(): React.JSX.Element {
    const fileInputRef = useRef<HTMLInputElement>(null);
    const navigate = useNavigate();
    const myInfo = useMyInfo();

    const [items, setItems] = useState<AttendanceItem[]>([]);
    const [loading, setLoading] = useState<boolean>(true);
    const [loadError, setLoadError] = useState<string | null>(null);
    const [gpsMessage, setGpsMessage] = useState<string | null>(null);
    const [gpsSuccess, setGpsSuccess] = useState<boolean>(false);

    const favoriteTeamName = KBO_TEAMS.find((team) => team.id === myInfo?.favoriteTeamId)?.name;
    const myTeamShortName = favoriteTeamName ? toShortTeamName(favoriteTeamName) : null;
    const joinDate = myInfo ? myInfo.createdAt.slice(0, 10).replace(/-/g, '.') : '-';

    // 응원팀 정보는 나중에 도착할 수 있어서, 서버 데이터(items)와 분리해 매번 계산한다.
    const records = useMemo<HistoryRecord[]>(
        () => items.map((item) => toGameRecord(item, myTeamShortName)),
        [items, myTeamShortName]
    );
    const history = records.slice(0, HISTORY_LIMIT);
    const stats: UserStats = {
        totalAttendances: records.length,
        wins: records.filter((r) => r.result === 'WIN').length,
        draws: records.filter((r) => r.result === 'DRAW').length,
        losses: records.filter((r) => r.result === 'LOSE').length,
    };

    const fetchAttendances = async (): Promise<void> => {
        setLoadError(null);
        try {
            const res = await axiosInstance.get<{ data: AttendanceItem[] }>('/attendances/me');
            setItems(res.data.data ?? []);
        } catch (err) {
            console.error('직관 기록 조회 실패:', err);
            setLoadError('직관 기록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.');
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        void fetchAttendances();
    }, []);

    const calculateWinRate = (wins: number, losses: number) => {
        const totalDecisions = wins + losses;
        if (totalDecisions === 0) return 0;
        return Math.round((wins / totalDecisions) * 100);
    };

    const winRate = calculateWinRate(stats.wins, stats.losses);

    const getBadgeInfo = (total: number, rate: number) => {
        if (total < 5) return { title: '직관 새싹', desc: '5경기 인증 시 배지가 부여돼요' };
        if (rate === 100) return { title: '무패 요정', desc: '직관 승률 100%' };
        if (rate >= 90) return { title: '초일류 승요', desc: '직관 승률 90% 이상' };
        if (rate >= 80) return { title: '엘리트 승요', desc: '직관 승률 80% 이상' };
        if (rate >= 70) return { title: '승리 요정', desc: '직관 승률 70% 이상' };
        if (rate < 30) return { title: '패배 요정', desc: '직관 승률 30% 미만' };
        return { title: '열혈 직관러', desc: '70% 넘으면 승리 요정' };
    };

    const badge = getBadgeInfo(stats.totalAttendances, winRate);

    const handleGpsVerify = (): void => {
        setGpsMessage(null);
        setGpsSuccess(false);

        if (!navigator.geolocation) {
            setGpsMessage('이 브라우저는 위치 정보를 지원하지 않습니다.');
            return;
        }

        navigator.geolocation.getCurrentPosition(
            async (position) => {
                const { latitude, longitude } = position.coords;
                try {
                    await axiosInstance.post('/attendances/gps', {
                        latitude,
                        longitude,
                    });
                    setGpsSuccess(true);
                    setGpsMessage('위치 인증이 완료되었습니다.');
                    await fetchAttendances();
                } catch (err) {
                    console.error('위치 인증 요청 실패:', err);
                    const serverMessage = axios.isAxiosError(err) ? err.response?.data?.message : undefined;
                    setGpsMessage(serverMessage ?? '위치 인증 서버 처리 중 오류가 발생했습니다. 다시 시도해 주세요.');
                }
            },
            (err) => {
                console.error('GPS 위치 조회 실패:', err.code, err.message);
                setGpsMessage(
                    err.code === 1
                        ? '위치 권한이 거부되어 있습니다. 브라우저 주소창 왼쪽에서 위치 권한을 허용해 주세요.'
                        : err.code === 3
                            ? '위치 정보를 가져오는 시간이 초과되었습니다. 다시 시도해 주세요.'
                            : '현재 위치를 가져올 수 없습니다. 위치 설정을 확인해 주세요.'
                );
            },
            {
                enableHighAccuracy: true,
                timeout: 10000,
                maximumAge: 0,
            }
        );
    };

    const handleOcrClick = () => fileInputRef.current?.click();
    const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const file = e.target.files?.[0];
        if (file) alert(`${file.name} 이미지를 분석 중입니다...`);
    };

    const handleEditProfile = () => {
        navigate('/profile-edit');
    };

    return (
        <div className="mypage-container">
            <style>
                {`
          .mypage-container { min-height: 100vh; padding: 32px 40px 80px; }
          .mypage-content { max-width: 1200px; margin: 0 auto; display: grid; grid-template-columns: 280px minmax(0, 1fr); gap: 24px; align-items: start; }
          .mypage-main { display: flex; flex-direction: column; gap: 16px; }
          .card { background: #fff; border: 1px solid #e2e8f0; border-radius: 12px; padding: 24px; }
          .card-title { font-size: 16px; font-weight: 700; color: #0f172a; }
          .card-desc { font-size: 13px; color: #64748b; margin-top: 4px; }

          .profile-avatar { width: 56px; height: 56px; border-radius: 50%; background: #fef2f2; color: #b91c1c; display: flex; align-items: center; justify-content: center; font-size: 20px; font-weight: 700; margin-bottom: 12px; }
          .profile-name { font-size: 18px; font-weight: 700; color: #0f172a; }
          .profile-team { font-size: 14px; color: #64748b; margin-top: 2px; }
          .profile-meta { border-top: 1px solid #e2e8f0; margin-top: 20px; padding-top: 16px; display: flex; flex-direction: column; gap: 12px; }
          .meta-label { font-size: 12px; color: #94a3b8; }
          .meta-value { font-size: 14px; color: #0f172a; word-break: break-all; }
          .btn-secondary { width: 100%; margin-top: 20px; padding: 10px; background: #fff; border: 1px solid #cbd5e1; border-radius: 8px; font-size: 14px; font-weight: 600; color: #334155; }
          .btn-secondary:hover { background: #f8fafc; }

          .stat-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
          .stat-card { background: #fff; border: 1px solid #e2e8f0; border-radius: 12px; padding: 20px; }
          .stat-label { font-size: 13px; color: #64748b; margin-bottom: 6px; }
          .stat-value { font-size: 26px; font-weight: 800; color: #0f172a; }
          .stat-value.accent { color: #E6002D; }
          .stat-value.small { font-size: 18px; padding-top: 6px; }
          .stat-sub { font-size: 12px; color: #94a3b8; margin-top: 4px; }

          .verify-card { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
          .verify-buttons { display: flex; gap: 8px; }
          .btn-outline { padding: 10px 16px; background: #fff; border: 1px solid #cbd5e1; border-radius: 8px; font-size: 14px; font-weight: 600; color: #334155; white-space: nowrap; }
          .btn-outline:hover { background: #f8fafc; }

          .history-list { margin-top: 12px; }
          .history-row { display: flex; justify-content: space-between; align-items: center; padding: 14px 0; border-top: 1px solid #f1f5f9; }
          .history-game { font-size: 15px; font-weight: 600; color: #0f172a; }
          .history-meta { font-size: 12px; color: #94a3b8; margin-top: 2px; }
          .history-result { font-size: 14px; font-weight: 700; }
          .history-result.win { color: #E6002D; }
          .history-result.lose { color: #64748b; }
          .history-result.draw { color: #475569; }
          .history-result.canceled { color: #94a3b8; text-decoration: line-through; }
          .history-result.none { color: #cbd5e1; }

          @media (max-width: 900px) {
            .mypage-container { padding: 24px 16px 80px; }
            .mypage-content { grid-template-columns: 1fr; }
            .stat-grid { grid-template-columns: 1fr 1fr; }
            .verify-card { flex-direction: column; align-items: flex-start; }
          }
        `}
            </style>

            <div className="mypage-content">
                <aside className="card">
                    <div className="profile-avatar">{myInfo?.nickname.charAt(0)}</div>
                    <div className="profile-name">{myInfo?.nickname ?? '-'}</div>
                    <div className="profile-team">{favoriteTeamName ? `${favoriteTeamName} 팬` : '응원팀 미설정'}</div>
                    <div className="profile-meta">
                        <div>
                            <div className="meta-label">이메일</div>
                            <div className="meta-value">{myInfo?.email ?? '-'}</div>
                        </div>
                        <div>
                            <div className="meta-label">가입일</div>
                            <div className="meta-value">{joinDate}</div>
                        </div>
                    </div>
                    <button className="btn-secondary" onClick={handleEditProfile}>프로필 수정</button>
                </aside>

                <div className="mypage-main">
                    <div className="stat-grid">
                        <div className="stat-card">
                            <div className="stat-label">직관 승률</div>
                            <div className="stat-value accent">{winRate}%</div>
                            <div className="stat-sub">무승부 제외 기준</div>
                        </div>
                        <div className="stat-card">
                            <div className="stat-label">전적</div>
                            <div className="stat-value">{stats.wins}승 {stats.losses}패</div>
                            <div className="stat-sub">{stats.totalAttendances}경기 · {stats.draws}무</div>
                        </div>
                        <div className="stat-card">
                            <div className="stat-label">등급</div>
                            <div className="stat-value small">{badge.title}</div>
                            <div className="stat-sub">{badge.desc}</div>
                        </div>
                    </div>

                    <section className="card verify-card">
                        <div>
                            <div className="card-title">직관 인증</div>
                            <div className="card-desc">경기장 위치나 티켓 사진으로 인증해요</div>
                            {gpsMessage && (
                                <p style={{ marginTop: '8px', fontSize: '13px', fontWeight: 600, color: gpsSuccess ? '#16a34a' : '#dc2626' }}>
                                    {gpsMessage}
                                </p>
                            )}
                        </div>
                        <div className="verify-buttons">
                            <button className="btn-outline" onClick={handleGpsVerify}>위치 인증</button>
                            <button className="btn-outline" onClick={handleOcrClick}>티켓 인증</button>
                            <input type="file" accept="image/*" ref={fileInputRef} style={{ display: 'none' }} onChange={handleFileChange} />
                        </div>
                    </section>

                    <section className="card">
                        <div className="card-title">최근 직관 기록</div>
                        <div className="history-list">
                            {loading ? (
                                <div className="card-desc">직관 기록을 불러오는 중입니다...</div>
                            ) : loadError ? (
                                <div className="card-desc" style={{ color: '#dc2626' }}>{loadError}</div>
                            ) : history.length === 0 ? (
                                <div className="card-desc">아직 직관 기록이 없습니다.</div>
                            ) : (
                                history.map((game) => (
                                    <div key={game.id} className="history-row">
                                        <div>
                                            <div className="history-game">{game.opponent}</div>
                                            <div className="history-meta">
                                                {game.date} · {game.stadium} · {game.verifyMethod === 'GPS' ? '위치 인증' : '티켓 인증'}
                                            </div>
                                        </div>
                                        <span className={`history-result ${RESULT_CLASS[game.result]}`}>
                                            {RESULT_LABEL[game.result]}
                                        </span>
                                    </div>
                                ))
                            )}
                        </div>
                    </section>
                </div>
            </div>
        </div>
    );
}
import React, { useState } from 'react';
import RecommendedGames from '../components/RecommendedGames';
import AiSummary from '../components/AiSummary';
import RecentSummary from '../components/RecentSummary';
import ReservationsLinks from '../components/ReservationsLinks';
import NoticeBoard from '../components/NoticeBoard';
import FavoriteTeamSelector from '../components/FavoriteTeamSelector.tsx';
import FavoriteTeamNotice from '../components/FavoriteTeamNotice';
import { findTeamNameById } from '../constants/teams';
import type { TeamName } from '../constants/teams';
import { useTargetGame } from '../hooks/useTargetGame';
import { useMyInfo } from '../hooks/useMyInfo';
import { getAccessToken } from '../utils/tokenStorage';

interface TeamDashboardProps {
    favoriteTeam: TeamName;
}

function TeamDashboard({ favoriteTeam }: TeamDashboardProps): React.JSX.Element {
    const { favoriteTeamId } = useTargetGame(favoriteTeam);

    return (
        <>
            <div className="dashboard-grid-main">
                <RecommendedGames favoriteTeam={favoriteTeam} />
                <AiSummary favoriteTeam={favoriteTeam} />
            </div>

            <div className="dashboard-grid-sub">
                <RecentSummary teamId={favoriteTeamId} />
                <ReservationsLinks />
            </div>
        </>
    );
}

export default function HomePage(): React.JSX.Element {
    const isLoggedIn = Boolean(getAccessToken());
    const myInfo = useMyInfo();
    // 홈에서 고른 팀은 둘러보기용이라 저장하지 않고, 고르기 전에는 회원 설정의 응원팀을 쓴다
    const [selectedTeam, setSelectedTeam] = useState<TeamName | null>(null);
    const favoriteTeam = selectedTeam ?? findTeamNameById(myInfo?.favoriteTeamId);
    const isMyInfoLoading = isLoggedIn && myInfo === null;

    const greeting = myInfo ? `${myInfo.nickname}님, 오늘 경기 확인해 보세요` : '오늘 경기 확인해 보세요';
    const subtitle = favoriteTeam
        ? `${favoriteTeam} 경기를 위닝PICK이 분석해 드려요`
        : '응원팀을 고르면 위닝PICK이 경기를 분석해 드려요';

    return (
        <div className="home-container">
            <div className="welcome-section">
                <div className="welcome-text">
                    <h1>{greeting}</h1>
                    <p>{subtitle}</p>
                </div>

                <div className="header-notice-wrapper">
                    <NoticeBoard />
                </div>

                <FavoriteTeamSelector value={favoriteTeam} onChange={setSelectedTeam} />
            </div>

            {favoriteTeam && <TeamDashboard favoriteTeam={favoriteTeam} />}

            {!favoriteTeam && !isMyInfoLoading && (
                <div className="dashboard-grid-sub">
                    <FavoriteTeamNotice isLoggedIn={isLoggedIn} />
                    <ReservationsLinks />
                </div>
            )}
        </div>
    );
}

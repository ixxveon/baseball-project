import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useLoginRedirect } from '../hooks/useLoginRedirect';

interface FavoriteTeamNoticeProps {
    isLoggedIn: boolean;
}

// 응원팀이 정해지지 않았을 때 홈 대시보드 대신 보여 주는 안내
export default function FavoriteTeamNotice({ isLoggedIn }: FavoriteTeamNoticeProps): React.JSX.Element {
    const navigate = useNavigate();
    const goToLogin = useLoginRedirect();

    if (isLoggedIn) {
        return (
            <div className="login-required-notice favorite-team-notice">
                <p className="login-required-message">
                    응원팀을 설정해 주세요. 설정한 팀 기준으로 추천 경기와 AI 분석을 보여 드려요.
                </p>
                <button type="button" className="login-required-btn" onClick={() => navigate('/profile-edit')}>
                    응원팀 설정하러 가기
                </button>
            </div>
        );
    }

    return (
        <div className="login-required-notice favorite-team-notice">
            <p className="login-required-message">
                오른쪽 위에서 응원팀을 고르면 추천 경기와 AI 분석을 볼 수 있어요.
                <br />
                로그인하면 응원팀을 저장해 둘 수 있어요.
            </p>
            <button type="button" className="login-required-btn" onClick={goToLogin}>
                로그인하기
            </button>
        </div>
    );
}

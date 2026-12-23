// @vitest-environment jsdom
import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { renderHook, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useTargetGame } from './useTargetGame';
import * as gamesApi from '../api/gamesApi';
import type { UpcomingGame } from '../api/gamesApi';

vi.mock('../api/gamesApi');

const TEAM_NAME = '삼성 라이온즈';
const TEAM_ID = 6;

const game = (over: Partial<UpcomingGame>): UpcomingGame => ({
    gameId: 1,
    matchDate: '2099-01-01',
    matchTime: '18:30',
    homeTeamId: 1,
    homeTeamName: 'LG 트윈스',
    awayTeamId: 2,
    awayTeamName: '두산 베어스',
    recommendationScore: null,
    awayRecommendationScore: null,
    ...over,
});

function setup(name: string) {
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    const wrapper = ({ children }: { children: React.ReactNode }) => (
        <QueryClientProvider client={client}>{children}</QueryClientProvider>
    );
    return renderHook(() => useTargetGame(name), { wrapper });
}

beforeEach(() => {
    vi.resetAllMocks();
});

describe('useTargetGame favoriteTeamId', () => {
    it('예정 경기가 없어도(비시즌) 상수에서 id를 반환한다', async () => {
        vi.mocked(gamesApi.fetchUpcomingGames).mockResolvedValue([]);
        const { result } = setup(TEAM_NAME);
        await waitFor(() => expect(result.current.loading).toBe(false));
        expect(result.current.favoriteTeamId).toBe(TEAM_ID);
        expect(result.current.targetGame).toBeNull();
    });

    it('응원팀 경기가 목록에 없어도 id를 반환한다', async () => {
        vi.mocked(gamesApi.fetchUpcomingGames).mockResolvedValue([game({})]);
        const { result } = setup(TEAM_NAME);
        await waitFor(() => expect(result.current.loading).toBe(false));
        expect(result.current.favoriteTeamId).toBe(TEAM_ID);
    });

    it('예정 경기 조회가 실패해도 id를 반환한다', async () => {
        vi.mocked(gamesApi.fetchUpcomingGames).mockRejectedValue(new Error('fail'));
        const { result } = setup(TEAM_NAME);
        await waitFor(() => expect(result.current.error).toBe(true));
        expect(result.current.favoriteTeamId).toBe(TEAM_ID);
    });

    it('응원팀 경기가 있어도 id는 상수 기준이다', async () => {
        vi.mocked(gamesApi.fetchUpcomingGames).mockResolvedValue([
            game({ homeTeamName: TEAM_NAME, homeTeamId: 777 }),
        ]);
        const { result } = setup(TEAM_NAME);
        await waitFor(() => expect(result.current.loading).toBe(false));
        expect(result.current.favoriteTeamId).toBe(TEAM_ID);
    });

    it('상수에도 없는 팀명이면 null', async () => {
        vi.mocked(gamesApi.fetchUpcomingGames).mockResolvedValue([]);
        const { result } = setup('없는팀');
        await waitFor(() => expect(result.current.loading).toBe(false));
        expect(result.current.favoriteTeamId).toBeNull();
    });
});
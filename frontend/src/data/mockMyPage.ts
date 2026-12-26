// frontend/src/data/mockMyPage.ts

// --- [타입 정의] ---
export interface UserStats {
    totalAttendances: number;
    wins: number;
    draws: number;
    losses: number;
}

export interface GameRecord {
    id: number;
    date: string;
    opponent: string;
    stadium: string;
    result: 'WIN' | 'LOSE' | 'DRAW' | 'CANCELED';
    verifyMethod: 'GPS' | 'TICKET' | 'UNVERIFIED';
}



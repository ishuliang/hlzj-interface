declare module 'sm-crypto' { export function sm4(): { encrypt(input: number[], key: string, options: Record<string, unknown>): number[] } }

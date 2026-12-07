package com.matrix;

/** Estado da Matrix, da parada de tempo e da expansão de domínio (sem imports de cliente). */
public class MatrixFlags {
    /** Visual da Matrix (céu e chuva de código). */
    public static volatile boolean clientActive = false;
    public static volatile boolean serverActive = false;
    /** Tempo parado (ZA WARUDO). */
    public static volatile boolean clientStop = false;
    public static volatile boolean serverStop = false;
    /** Tick do servidor em que o tempo volta sozinho (-1 = sem limite). */
    public static volatile int stopEndTick = -1;
    /** Momento (ms) da última mudança da parada de tempo, para o efeito na tela. */
    public static volatile long changedAt = 0L;

    /** Raio da expansão de domínio, em blocos. */
    public static final double DOMAIN_RADIUS = 24.0;
    /** Expansão de domínio no cliente: posição, início e duração (ms). */
    public static volatile boolean domainOn = false;
    public static volatile long domainStart = 0L;
    public static volatile long domainMs = 0L;
    public static volatile double domainX = 0.0;
    public static volatile double domainY = 0.0;
    public static volatile double domainZ = 0.0;

    private MatrixFlags() {}
}

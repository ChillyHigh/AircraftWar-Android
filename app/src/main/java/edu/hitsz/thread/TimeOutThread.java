package edu.hitsz.thread;

public class TimeOutThread extends Thread {
    private final Object lock = new Object();
    private long remainingMillis;
    private long lastUpdateMillis;
    private boolean paused;
    private final Runnable onExpire;

    public TimeOutThread(long durationMs, Runnable onExpire) {
        remainingMillis = durationMs;
        lastUpdateMillis = nowMillis();
        this.onExpire = onExpire;
        setDaemon(true);
    }

    public void extend(long durationMs) {
        synchronized (lock) {
            updateRemaining();
            remainingMillis = Math.max(remainingMillis, 0L) + durationMs;
            lock.notifyAll();
        }
    }

    public void pauseTimer() {
        synchronized (lock) {
            updateRemaining();
            paused = true;
            lock.notifyAll();
        }
    }

    public void resumeTimer() {
        synchronized (lock) {
            if (paused) {
                lastUpdateMillis = nowMillis();
                paused = false;
                lock.notifyAll();
            }
        }
    }

    private static long nowMillis() {
        return System.nanoTime() / 1_000_000L;
    }

    private void updateRemaining() {
        if (!paused) {
            long now = nowMillis();
            remainingMillis -= now - lastUpdateMillis;
            lastUpdateMillis = now;
        }
    }

    @Override
    public void run() {
        synchronized (lock) {
            while (true) {
                try {
                    if (paused) {
                        lock.wait();
                        continue;
                    }
                    updateRemaining();
                    if (remainingMillis <= 0L) {
                        break;
                    }
                    lock.wait(remainingMillis);
                } catch (InterruptedException e) {
                    interrupt();
                    return;
                }
            }
        }
        onExpire.run();
    }
}

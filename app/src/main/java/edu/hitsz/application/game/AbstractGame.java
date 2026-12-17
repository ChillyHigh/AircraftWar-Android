package edu.hitsz.application.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.aircraft.enemy.BossEnemy;
import edu.hitsz.application.AudioManager;
import edu.hitsz.application.GameRenderer;
import edu.hitsz.application.HeroController;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.factory.*;
import edu.hitsz.prop.BaseProp;
import edu.hitsz.prop.BombProp;
import edu.hitsz.prop.FreezeProp;

import java.util.LinkedList;
import java.util.List;

/**
 * 游戏主面板，游戏启动
 *
 * @author hitsz
 */
public abstract class AbstractGame extends SurfaceView
        implements SurfaceHolder.Callback, Runnable {
    public static final int MSG_GAME_OVER = 1;
    public static final int MSG_SCORE_CHANGED = 2;
    private int reportedScore;
    private Handler gameHandler;

    public void setGameHandler(Handler handler) {
        gameHandler = handler;
    }

    private int backGroundTop = 0;

    // 游戏逻辑更新间隔
    private final int timeInterval = 20;

    private final HeroAircraft heroAircraft;
    protected final List<AbstractEnemy> enemyAircrafts;
    protected final List<EnemyFactory> enemyFactories;
    private final List<BaseBullet> heroBullets;
    private final List<BaseBullet> enemyBullets;
    private final List<BaseProp> props;

    protected Bitmap backgroundImage;

    // 屏幕中出现的敌机最大数量
    protected int enemyMaxNumber = 5;

    // 敌机生成周期
    protected double enemySpawnCycle = 20;

    // 英雄机和敌机射击周期
    protected double enemyShootCycle = 20;
    private int enemyShootCounter = 0;

    protected double heroShootCycle = 20;
    private int heroShootCounter = 0;
    protected double enemyHpRate = 1.0;
    protected double enemySpeedRate = 1.0;
    protected double bossHpRate = 1.0;
    protected double eliteEnemyRate = 0.25;

    // 当前玩家分数
    protected int score = 0;

    // 游戏结束标志
    private boolean gameOverFlag = false;
    private boolean bossBgmPlaying = false;

    private final SurfaceHolder holder;
    private Thread gameThread;
    private volatile boolean running;
    private boolean surfaceReady;
    private boolean activityActive;
    private boolean initialized;
    private GameRenderer renderer;
    private int surfaceWidth;
    private int surfaceHeight;

    public AbstractGame(Context context) {
        super(context);
        holder = getHolder();
        holder.addCallback(this);
        ImageManager.load(getContext().getApplicationContext());
        heroAircraft = HeroAircraft.getHeroAircraft();

        enemyAircrafts = new LinkedList<>();
        enemyFactories = List.of(
                new MobEnemyFactory(),
                new EliteEnemyFactory(),
                new ElitePlusEnemyFactory(),
                new EliteProEnemyFactory());
        heroBullets = new LinkedList<>();
        enemyBullets = new LinkedList<>();
        props = new LinkedList<>();
    }

    private void initializeGame() {
        if (initialized) {
            return;
        }
        backgroundImage = getModeBackground();
        initializeDifficulty();
        renderer = new GameRenderer(holder, backgroundImage);
        initialized = true;
    }

    protected abstract Bitmap getModeBackground();

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        initializeGame();
        surfaceReady = true;
        startGameThreadIfReady();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder,
            int format, int width, int height) {
        surfaceWidth = width;
        surfaceHeight = height;
        renderer.resize(width, height);
        startGameThreadIfReady();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        surfaceReady = false;
        surfaceWidth = 0;
        surfaceHeight = 0;
        setOnTouchListener(null);
        stopGameThread();
    }

    public void resumeGame() {
        activityActive = true;
        startGameThreadIfReady();
    }

    public void pauseGame() {
        activityActive = false;
        setOnTouchListener(null);
        stopGameThread();
    }

    private void startGameThreadIfReady() {
        if (!surfaceReady || !activityActive || !initialized
                || surfaceWidth <= 0 || surfaceHeight <= 0 || gameThread != null
                || gameOverFlag) {
            return;
        }
        setOnTouchListener(new HeroController(heroAircraft, renderer));
        resumeTimers();
        running = true;
        gameThread = new Thread(this, "aircraft-game-loop");
        gameThread.start();
    }

    private void stopGameThread() {
        running = false;
        if (gameThread == null) {
            return;
        }
        gameThread.interrupt();
        try {
            gameThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("游戏线程退出等待被中断", e);
        }
        gameThread = null;
    }

    private void pauseTimers() {
        heroAircraft.pauseTimer();
        for (AbstractEnemy enemy : enemyAircrafts) {
            enemy.pauseTimer();
        }
        for (BaseBullet bullet : enemyBullets) {
            ((EnemyBullet) bullet).pauseTimer();
        }
    }

    private void resumeTimers() {
        heroAircraft.resumeTimer();
        for (AbstractEnemy enemy : enemyAircrafts) {
            enemy.resumeTimer();
        }
        for (BaseBullet bullet : enemyBullets) {
            ((EnemyBullet) bullet).resumeTimer();
        }
    }

    @Override
    public void run() {
        long previous = System.nanoTime();
        long accumulated = 0L;
        long stepNanos = timeInterval * 1_000_000L;
        try {
            while (running && !gameOverFlag) {
                long frameStart = System.nanoTime();
                accumulated += frameStart - previous;
                previous = frameStart;
                synchronized (heroAircraft) {
                    while (accumulated >= stepNanos && !gameOverFlag) {
                        accumulated -= stepNanos;
                        tick();
                        // 在逻辑更新后通知页面，计分规则仍由原有Action处理。
                        if (score != reportedScore) {
                            reportedScore = score;
                            Message message = Message.obtain();
                            message.what = MSG_SCORE_CHANGED;
                            message.arg1 = score;
                            gameHandler.sendMessage(message);
                        }
                    }
                    renderer.render(heroAircraft, heroBullets, enemyBullets,
                            enemyAircrafts, props, score, backGroundTop);
                    backGroundTop += 1;
                    if (backGroundTop == Main.WINDOW_HEIGHT) {
                        backGroundTop = 0;
                    }
                }
                long remaining = stepNanos - (System.nanoTime() - frameStart);
                if (remaining > 0L) {
                    try {
                        Thread.sleep(remaining / 1_000_000L,
                                (int) (remaining % 1_000_000L));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        } finally {
            running = false;
            pauseTimers();
            if (gameOverFlag) {
                Message message = Message.obtain();
                message.what = MSG_GAME_OVER;
                Bundle result = new Bundle();
                result.putInt("score", score);
                result.putString("difficulty", getDifficultyName());
                message.setData(result);
                gameHandler.sendMessage(message);
            }
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private void tick() {
        updateDifficulty();
        spawnEnemy();
        updateBossBgm();
        spawnBoss();

        // 飞机射出子弹
        shootAction();
        // 子弹移动
        bulletsMoveAction();
        // 飞机移动
        aircraftMoveAction();
        // 道具移动
        propsMoveAction();
        // 撞击检测
        crashCheckAction();
        // 后处理
        postProcessAction();
        updateBossBgm();
        // 游戏结束检查
        checkResultAction();
    }

    // ***********************
    // 钩子方法
    // ***********************
    protected abstract void initializeDifficulty();

    protected abstract void updateDifficulty();

    protected abstract void spawnEnemy();

    protected abstract void spawnBoss();

    protected abstract String getDifficultyName();


    /**
     * 应用敌机工厂的倍率设置
     */
    protected void applyEnemyFactoryRates() {
        for (EnemyFactory enemyFactory : enemyFactories) {
            enemyFactory.setRates(enemyHpRate, enemySpeedRate);
        }
    }

    protected EnemyFactory chooseEnemyFactory() {
        if (Math.random() < 1 - eliteEnemyRate) {
            return enemyFactories.get(0);
        }
        return enemyFactories.get(1 + (int) (Math.random() * (enemyFactories.size() - 1)));
    }

    protected void upgradeEnemyDifficulty(double eliteRateStep, double spawnCycleStep, double hpRateStep, double speedRateStep) {
        eliteEnemyRate = Math.min(0.95, eliteEnemyRate + eliteRateStep);
        enemySpawnCycle = Math.max(6.0, enemySpawnCycle - spawnCycleStep);
        enemyHpRate += hpRateStep;
        enemySpeedRate += speedRateStep;
        applyEnemyFactoryRates();
    }

    protected BossEnemyFactory createBossEnemyFactory() {
        BossEnemyFactory bossEnemyFactory = new BossEnemyFactory();
        bossEnemyFactory.setRates(bossHpRate, enemySpeedRate);
        return bossEnemyFactory;
    }


    // ***********************
    // Action 各部分
    // ***********************
    private void shootAction() {
        enemyShootCounter++;
        if (enemyShootCounter >= enemyShootCycle) {
            enemyShootCounter = 0;
            // 敌机射击
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                enemyBullets.addAll(enemyAircraft.shoot());
            }
        }
        heroShootCounter++;
        if (heroShootCounter >= heroShootCycle) {
            heroShootCounter = 0;
            // 英雄机射击
            heroBullets.addAll(heroAircraft.shoot());
        }
    }

    private void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
        }
    }

    private void aircraftMoveAction() {
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            enemyAircraft.forward();
        }
    }

    private void propsMoveAction() {
        for (BaseProp prop : props) {
            prop.forward();
        }
    }

    /**
     * 碰撞检测：
     * 1. 敌机攻击英雄
     * 2. 英雄攻击/撞击敌机
     * 3. 英雄获得补给
     */
    private void crashCheckAction() {
        // 敌机子弹攻击英雄
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid()) {
                continue;
            }
            if (heroAircraft.crash(bullet)) {
                // 英雄机撞击到敌机子弹
                // 英雄机损失一定生命值
                heroAircraft.decreaseHp(bullet.getPower());
                bullet.vanish();
            }
        }

        // 英雄子弹攻击敌机
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (AbstractEnemy enemyAircraft : enemyAircrafts) {
                if (enemyAircraft.notValid()) {
                    // 已被其他子弹击毁的敌机，不再检测
                    // 避免多个子弹重复击毁同一敌机的判定
                    continue;
                }
                if (enemyAircraft.crash(bullet)) {
                    // 敌机撞击到英雄机子弹
                    // 敌机损失一定生命值
                    AudioManager.playSound(AudioManager.BULLET_HIT);
                    enemyAircraft.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    if (enemyAircraft.notValid()) {
                        score += enemyAircraft.getScore();
                        props.addAll(enemyAircraft.dropProp());
                    }
                }
                // 英雄机 与 敌机 相撞，均损毁
                if (enemyAircraft.crash(heroAircraft) || heroAircraft.crash(enemyAircraft)) {
                    enemyAircraft.vanish();
                    heroAircraft.decreaseHp(Integer.MAX_VALUE);
                }
            }
        }

        for (BaseProp prop : props) {
            if (prop.notValid()) {
                continue;
            }
            if (heroAircraft.crash(prop)) {
                if (prop instanceof BombProp bombProp) {
                    for (AbstractEnemy enemyAircraft : enemyAircrafts) {
                        if (!enemyAircraft.notValid()) {
                            bombProp.addObserver(enemyAircraft);
                        }
                    }
                    for (BaseBullet bullet : enemyBullets) {
                        if (!bullet.notValid() && bullet instanceof EnemyBullet enemyBullet) {
                            bombProp.addObserver(enemyBullet);
                        }
                    }
                } else if (prop instanceof FreezeProp freezeProp) {
                    for (AbstractEnemy enemyAircraft : enemyAircrafts) {
                        if (!enemyAircraft.notValid()) {
                            freezeProp.addObserver(enemyAircraft);
                        }
                    }
                    for (BaseBullet bullet : enemyBullets) {
                        if (!bullet.notValid() && bullet instanceof EnemyBullet enemyBullet) {
                            freezeProp.addObserver(enemyBullet);
                        }
                    }
                }
                // 英雄机撞击到道具
                // 道具生效
                AudioManager.playSound(AudioManager.GET_SUPPLY);
                prop.activate();
                prop.vanish();
            }
        }

    }

    /**
     * 后处理：
     * 1. 删除无效的子弹
     * 2. 删除无效的敌机
     * 3. 删除无效的道具
     */
    private void postProcessAction() {
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyAircrafts.removeIf(AbstractFlyingObject::notValid);
        props.removeIf(AbstractFlyingObject::notValid);
    }

    /**
     * 检查游戏是否结束，若结束：关闭线程池
     */
    private void checkResultAction() {
        // 游戏结束检查英雄机是否存活
        if (heroAircraft.getHp() <= 0) {
            gameOverFlag = true;
            System.out.println("Game Over!");
            AudioManager.stopBGM();
            AudioManager.playSound(AudioManager.GAME_OVER);
            post(() -> setOnTouchListener(null));
        }
    }

    private void updateBossBgm() {
        boolean hasBossAlive = false;
        for (AbstractEnemy enemyAircraft : enemyAircrafts) {
            if (!enemyAircraft.notValid() && enemyAircraft instanceof BossEnemy) {
                hasBossAlive = true;
                break;
            }
        }
        if (hasBossAlive && !bossBgmPlaying) {
            AudioManager.playBGM(AudioManager.BGM_BOSS);
            bossBgmPlaying = true;
        } else if (!hasBossAlive && bossBgmPlaying) {
            AudioManager.playBGM(AudioManager.BGM);
            bossBgmPlaying = false;
        }
    }

}

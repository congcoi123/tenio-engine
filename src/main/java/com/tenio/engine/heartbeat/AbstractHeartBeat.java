/*
The MIT License

Copyright (c) 2016-2027 kong <congcoi123@gmail.com>

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
*/

package com.tenio.engine.heartbeat;

import com.tenio.common.logger.AbstractLogger;
import com.tenio.engine.message.ExtraMessage;
import com.tenio.engine.physic2d.graphic.Paint;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.Objects;
import java.util.TreeSet;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Fixed-step heartbeat with one simulation-thread owner. External control is requested rather than
 * executed on the caller; delayed messages are dequeued before application callbacks. Debug drawing
 * runs on the owner and publishes completed images to the Swing event thread.
 */
public abstract class AbstractHeartBeat extends AbstractLogger
        implements Callable<Void>, ActionListener {

    /** Target updates and rendered frames per second. */
    private static final int TARGET_FPS = 60;
    /** Number of nanoseconds per second. */
    private static final long NANOS_PER_SECOND = TimeUnit.SECONDS.toNanos(1);
    /** Length of a nominal update in nanoseconds. */
    private static final long UPDATE_NANOS = NANOS_PER_SECOND / TARGET_FPS;
    /** Maximum catch-up steps in one loop iteration. */
    private static final int MAX_UPDATES_BEFORE_RENDER = 5;
    /** Maximum message deliveries before completing a simulation tick. */
    private static final int MAX_MESSAGES_PER_UPDATE = 256;
    /** Maximum pending debug actions. */
    private static final int DEBUG_ACTION_CAPACITY = 32;
    /** Sleep interval while paused, in milliseconds. */
    private static final long PAUSE_POLL_MILLIS = 10;
    /** Width of the game panel status labels' margin, in pixels. */
    private static final int STATUS_MARGIN = 5;
    /** Vertical baseline of status labels, in pixels. */
    private static final int STATUS_BASELINE = 10;
    /** Horizontal offset for the centered CCU indicator, in pixels. */
    private static final int CCU_OFFSET = 30;
    /** Divisor for positioning the CCU label around the panel midpoint. */
    private static final int HORIZONTAL_MIDPOINT_DIVISOR = 2;

    private TreeSet<HeartbeatMessage> listener;
    private boolean assigned;
    private final AtomicBoolean started;
    private final ArrayBlockingQueue<Runnable> debugActions;
    private final Object imageGate;
    private final int viewWidth;
    private final int viewHeight;
    private BufferedImage frontImage;
    private BufferedImage backImage;
    private JFrame frame;
    private GamePanel gamePanel;
    private JButton action1;
    private JButton action2;
    private JButton action3;
    private volatile int currentFps;
    private volatile int currentCcu;
    private volatile boolean running;
    private volatile boolean paused;
    private volatile boolean debugging;

    /** Constructs a headless fixed-step heartbeat. */
    public AbstractHeartBeat() {
        this(0, 0);
    }

    /**
     * Constructs a heartbeat with optional debug view dimensions.
     *
     * @param viewWidth debug view width in pixels
     * @param viewHeight debug view height in pixels
     */
    public AbstractHeartBeat(int viewWidth, int viewHeight) {
        this.listener = new TreeSet<>();
        this.started = new AtomicBoolean();
        this.debugActions = new ArrayBlockingQueue<>(DEBUG_ACTION_CAPACITY);
        this.imageGate = new Object();
        this.currentFps = TARGET_FPS;
        this.running = true;
        if (viewWidth < 0 || viewHeight < 0) {
            throw new IllegalArgumentException("Invalid debug view dimensions");
        }
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
    }

    /**
     * Installs a caller-owned mailbox before the heartbeat starts. A heartbeat instance may run
     * only once; use a fresh instance when restarting it.
     *
     * @param listener message mailbox
     */
    public synchronized void setMessageListener(TreeSet<HeartbeatMessage> listener) {
        if (started.get() || assigned) {
            throw new IllegalStateException("Heartbeat already started");
        }
        this.listener = Objects.requireNonNull(listener, "listener");
        assigned = true;
    }

    /** Requests cooperative shutdown. The manager also interrupts the owning thread. */
    final void requestStop() {
        running = false;
    }

    /**
     * Requests a pause or resume transition. Hooks execute on the simulation thread.
     *
     * @param pause requested pause state
     */
    protected void pause(boolean pause) {
        paused = pause;
    }

    /**
     * Returns the current measured loop rate.
     *
     * @return frames per second
     */
    protected int getFps() {
        return currentFps;
    }

    /**
     * Opens the optional Swing debug view on the event dispatch thread.
     *
     * @param title debug window title
     */
    public void debug(String title) {
        if (viewWidth <= 0 || viewHeight <= 0) {
            throw new IllegalStateException("Positive debug view dimensions are required");
        }
        SwingUtilities.invokeLater(() -> {
            if (!running || frame != null) {
                return;
            }
            frame = new JFrame(title);
            gamePanel = new GamePanel();
            action1 = new JButton("Action 1");
            action2 = new JButton("Action 2");
            action3 = new JButton("Action 3");
            var content = frame.getContentPane();
            content.setLayout(new BorderLayout());
            var controls = new JPanel(new GridLayout(1, 0));
            controls.add(action1);
            controls.add(action2);
            controls.add(action3);
            content.add(gamePanel, BorderLayout.CENTER);
            content.add(controls, BorderLayout.SOUTH);
            action1.addActionListener(this);
            action2.addActionListener(this);
            action3.addActionListener(this);
            frame.setSize(viewWidth, viewHeight);
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent event) {
                    debugging = false;
                    frame = null;
                }
            });
            frame.setVisible(true);
            debugging = true;
        });
    }

    /**
     * Updates the informational concurrent-user indicator.
     *
     * @param currentCcu current concurrent user count
     */
    public void setCcu(int currentCcu) {
        this.currentCcu = currentCcu;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        var source = event.getSource();
        Runnable action = source == action1 ? this::onAction1
                : source == action2 ? this::onAction2 : source == action3 ? this::onAction3 : null;
        if (action != null && !debugActions.offer(action) && isWarnEnabled()) {
            warn("Heartbeat debug action mailbox is full");
        }
    }

    @Override
    public Void call() {
        synchronized (this) {
            if (!started.compareAndSet(false, true)) {
                throw new IllegalStateException("Heartbeat already started");
            }
        }
        if (!running) {
            return null;
        }
        try {
            onCreate();
            loop();
            return null;
        } finally {
            running = false;
            debugActions.clear();
            synchronized (listener) {
                listener.clear();
            }
            try {
                onDispose();
            } finally {
                if (viewWidth > 0 && viewHeight > 0) {
                    SwingUtilities.invokeLater(() -> {
                        if (frame != null) {
                            frame.dispose();
                        }
                    });
                }
            }
        }
    }

    private void loop() {
        long previous = System.nanoTime();
        long fpsStart = previous;
        long accumulator = 0;
        int frames = 0;
        boolean appliedPause = false;
        while (running && !Thread.currentThread().isInterrupted()) {
            boolean requestedPause = paused;
            if (requestedPause != appliedPause) {
                if (requestedPause) {
                    onPause();
                } else {
                    onResume();
                }
                appliedPause = requestedPause;
            }
            drainDebugActions();
            long now = System.nanoTime();
            if (appliedPause) {
                previous = now;
                accumulator = 0;
                fpsStart = now;
                frames = 0;
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(PAUSE_POLL_MILLIS));
                continue;
            }

            long elapsed = now - previous;
            previous = now;
            accumulator += Math.max(0, Math.min(elapsed, UPDATE_NANOS * MAX_UPDATES_BEFORE_RENDER));
            int updates = 0;
            while (running && accumulator >= UPDATE_NANOS && updates < MAX_UPDATES_BEFORE_RENDER) {
                drainMessages(now);
                if (!running) {
                    break;
                }
                onUpdate(1.0f / TARGET_FPS);
                accumulator -= UPDATE_NANOS;
                updates++;
            }
            if (updates > 0) {
                if (debugging) {
                    renderFrame();
                }
                frames++;
            }
            if (now - fpsStart >= NANOS_PER_SECOND) {
                currentFps = frames;
                frames = 0;
                fpsStart = now;
            }
            long work = System.nanoTime() - now;
            LockSupport.parkNanos(Math.max(0, UPDATE_NANOS - accumulator - work));
        }
    }

    private void drainDebugActions() {
        for (int i = 0; i < DEBUG_ACTION_CAPACITY && running; i++) {
            var action = debugActions.poll();
            if (action == null) {
                return;
            }
            action.run();
        }
    }

    private void drainMessages(long now) {
        for (int i = 0; i < MAX_MESSAGES_PER_UPDATE && running; i++) {
            HeartbeatMessage message;
            synchronized (listener) {
                if (listener.isEmpty() || !listener.last().isDue(now)) {
                    return;
                }
                message = listener.pollLast();
            }
            onMessage(message.getMessage());
        }
    }

    private void renderFrame() {
        if (backImage == null) {
            backImage = new BufferedImage(viewWidth, viewHeight, BufferedImage.TYPE_INT_RGB);
        }
        var graphics = backImage.createGraphics();
        var paint = Paint.getInstance();
        try {
            paint.startDrawing(graphics);
            paint.fillRect(Color.WHITE, 0, 0, viewWidth, viewHeight);
            onRender(paint);
        } finally {
            paint.endDrawing();
            graphics.dispose();
        }
        synchronized (imageGate) {
            var displayed = frontImage;
            frontImage = backImage;
            backImage = displayed;
        }
        var panel = gamePanel;
        if (panel != null) {
            panel.repaint();
        }
    }

    /**
     * Updates the first debug action label on the event thread.
     *
     * @param text button text
     * @param color button background
     */
    public void setTextAction1(String text, Color color) {
        SwingUtilities.invokeLater(() -> setActionText(action1, text, color));
    }

    /**
     * Updates the second debug action label on the event thread.
     *
     * @param text button text
     * @param color button background
     */
    public void setTextAction2(String text, Color color) {
        SwingUtilities.invokeLater(() -> setActionText(action2, text, color));
    }

    /**
     * Updates the third debug action label on the event thread.
     *
     * @param text button text
     * @param color button background
     */
    public void setTextAction3(String text, Color color) {
        SwingUtilities.invokeLater(() -> setActionText(action3, text, color));
    }

    private static void setActionText(JButton button, String text, Color color) {
        if (button != null) {
            button.setText(text);
            button.setBackground(color);
        }
    }

    /** Creates game state on the heartbeat owner. */
    protected abstract void onCreate();

    /**
     * Handles a delivered message on the heartbeat owner.
     *
     * @param message application message
     */
    protected abstract void onMessage(ExtraMessage message);

    /**
     * Advances gameplay by the fixed delta.
     *
     * @param deltaTime seconds per simulation step
     */
    protected abstract void onUpdate(float deltaTime);

    /**
     * Draws the optional debug frame on the heartbeat owner.
     *
     * @param paint painting context
     */
    protected abstract void onRender(Paint paint);

    /** Handles a requested pause on the heartbeat owner. */
    protected abstract void onPause();

    /** Handles a requested resume on the heartbeat owner. */
    protected abstract void onResume();

    /** Releases game state on the heartbeat owner after loop termination. */
    protected abstract void onDispose();

    /** Handles the first debug action on the heartbeat owner. */
    protected abstract void onAction1();

    /** Handles the second debug action on the heartbeat owner. */
    protected abstract void onAction2();

    /** Handles the third debug action on the heartbeat owner. */
    protected abstract void onAction3();

    /** Copies completed debug images on the Swing event thread; never accesses simulation state. */
    private final class GamePanel extends JPanel {

        /** Serializable class identity. */
        private static final long serialVersionUID = -768827954326690612L;

        @Override
        public void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            synchronized (imageGate) {
                if (frontImage != null) {
                    graphics.drawImage(frontImage, 0, 0, null);
                }
            }
            graphics.setColor(Color.BLACK);
            graphics.drawString("FPS: " + currentFps, STATUS_MARGIN, STATUS_BASELINE);
            graphics.setColor(Color.RED);
            graphics.drawString("CCU: " + currentCcu,
                    getWidth() / HORIZONTAL_MIDPOINT_DIVISOR - CCU_OFFSET, STATUS_BASELINE);
        }
    }
}

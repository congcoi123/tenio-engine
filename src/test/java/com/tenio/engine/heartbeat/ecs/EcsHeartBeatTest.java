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

package com.tenio.engine.heartbeat.ecs;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.tenio.engine.ecs.system.ExecuteSystem;
import com.tenio.engine.ecs.system.InitializeSystem;
import com.tenio.engine.ecs.system.RenderSystem;
import com.tenio.engine.ecs.system.TearDownSystem;
import com.tenio.engine.message.ExtraMessage;
import com.tenio.engine.physic2d.graphic.Paint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Verifies that each heartbeat callback delegates to the relevant ECS system stage. */
class EcsHeartBeatTest {

    private EcsHeartBeat heartBeat;

    @BeforeEach
    void setUp() {
        heartBeat = new EcsHeartBeat(800, 600);
    }

    @Test
    void testConstructor() {
        assertNotNull(heartBeat);
    }

    @Test
    void testAddSystem() {
        var system = mock(ExecuteSystem.class);
        heartBeat.addSystem(system);
        heartBeat.onUpdate(0.25f);
        verify(system).execute(0.25f);
    }

    @Test
    void testClearSystems() {
        var system = mock(InitializeSystem.class);
        heartBeat.addSystem(system);
        heartBeat.clearSystems();
        heartBeat.onCreate();
        verifyNoInteractions(system);
    }

    @Test
    void testOnCreate() {
        var system = mock(InitializeSystem.class);
        heartBeat.addSystem(system);
        heartBeat.onCreate();
        verify(system).initialize();
    }

    @Test
    void testOnMessage() {
        var message = mock(ExtraMessage.class);
        heartBeat.onMessage(message);
        verifyNoInteractions(message);
    }

    @Test
    void testOnUpdate() {
        var system = mock(ExecuteSystem.class);
        heartBeat.addSystem(system);
        heartBeat.onUpdate(0.016f);
        verify(system).execute(0.016f);
    }

    @Test
    void testOnRender() {
        var system = mock(RenderSystem.class);
        var paint = Paint.getInstance();
        heartBeat.addSystem(system);
        heartBeat.onRender(paint);
        verify(system).render(paint);
    }

    @Test
    void testOnPause() {
        var execute = mock(ExecuteSystem.class);
        var render = mock(RenderSystem.class);
        heartBeat.addSystem(execute);
        heartBeat.addSystem(render);
        heartBeat.onPause();
        heartBeat.onUpdate(0.016f);
        heartBeat.onRender(Paint.getInstance());
        verifyNoInteractions(execute, render);
    }

    @Test
    void testOnResume() {
        var system = mock(ExecuteSystem.class);
        heartBeat.addSystem(system);
        heartBeat.onPause();
        heartBeat.onUpdate(0.016f);
        heartBeat.onResume();
        heartBeat.onUpdate(0.032f);
        verify(system).execute(0.032f);
        verifyNoMoreInteractions(system);
    }

    @Test
    void testOnDispose() {
        var system = mock(TearDownSystem.class);
        heartBeat.addSystem(system);
        heartBeat.onDispose();
        verify(system).tearDown();
    }

    @Test
    void testActionHooksDoNotDispatchEcsWork() {
        var system = mock(ExecuteSystem.class);
        heartBeat.addSystem(system);
        heartBeat.onAction1();
        heartBeat.onAction2();
        heartBeat.onAction3();
        verifyNoInteractions(system);
    }
}

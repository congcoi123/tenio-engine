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

package com.tenio.engine.physic2d.utility;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import com.tenio.engine.physic2d.common.BaseGameEntity;
import com.tenio.engine.physic2d.math.Vector2;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Exercises entity overlap, neighbor tagging, collision separation and segment queries. */
class EntitiesRelationshipTest {

  @Test
  void testEnforceNonPenetrationConstraint() {
    var entity =
        mock(
            BaseGameEntity.class,
            withSettings().useConstructor().defaultAnswer(CALLS_REAL_METHODS));
    entity.setPosition(3f, 4f);
    entity.setBoundingRadius(4f);
    var neighbor = mock(BaseGameEntity.class);
    when(neighbor.getPosition()).thenReturn(Vector2.valueOf(0f, 0f));
    when(neighbor.getBoundingRadius()).thenReturn(6f);
    EntitiesRelationship.enforceNonPenetrationConstraint(entity, List.of(entity, neighbor));
    assertEquals(6f, entity.getPositionX(), 0.000001f);
    assertEquals(8f, entity.getPositionY(), 0.000001f);
  }

  @Test
  void testEnforceNonPenetrationConstraint2() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    doNothing().when(baseGameEntity).setPosition(any());
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());
    BaseGameEntity baseGameEntity1 = mock(BaseGameEntity.class);
    when(baseGameEntity1.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity1.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity1);
    EntitiesRelationship
        .<BaseGameEntity, List<BaseGameEntity>>enforceNonPenetrationConstraint(
            baseGameEntity, baseGameEntityList);
    verify(baseGameEntity).getBoundingRadius();
    verify(baseGameEntity, atLeast(1)).getPosition();
    verify(baseGameEntity).setPosition(any());
    verify(baseGameEntity1).getBoundingRadius();
    verify(baseGameEntity1).getPosition();
  }

  @Test
  void testEnforceNonPenetrationConstraint3() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    doNothing().when(baseGameEntity).setPosition(any());
    when(baseGameEntity.getBoundingRadius()).thenReturn(Float.NaN);
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());
    BaseGameEntity baseGameEntity1 = mock(BaseGameEntity.class);
    when(baseGameEntity1.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity1.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity1);
    EntitiesRelationship
        .<BaseGameEntity, List<BaseGameEntity>>enforceNonPenetrationConstraint(
            baseGameEntity, baseGameEntityList);
    verify(baseGameEntity).getBoundingRadius();
    verify(baseGameEntity).getPosition();
    verify(baseGameEntity1).getBoundingRadius();
    verify(baseGameEntity1).getPosition();
  }

  @Test
  void testGetEntityLineSegmentIntersections() {
    ArrayList<BaseGameEntity> entities = new ArrayList<BaseGameEntity>();
    Vector2 vectorA = Vector2.newInstance();
    assertTrue(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>getEntityLineSegmentIntersections(
                entities, "The One To Ignore", vectorA, Vector2.newInstance())
            .isEmpty());
  }

  @Test
  void testGetEntityLineSegmentIntersections2() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 vectorA = Vector2.newInstance();
    assertEquals(
        1,
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>getEntityLineSegmentIntersections(
                baseGameEntityList, "The One To Ignore", vectorA, Vector2.newInstance())
            .size());
    verify(baseGameEntity).getBoundingRadius();
    verify(baseGameEntity).getId();
    verify(baseGameEntity, atLeast(1)).getPosition();
  }

  @Test
  void testGetEntityLineSegmentIntersections3() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(0.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 vectorA = Vector2.newInstance();
    assertTrue(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>getEntityLineSegmentIntersections(
                baseGameEntityList, "The One To Ignore", vectorA, Vector2.newInstance())
            .isEmpty());
    verify(baseGameEntity).getBoundingRadius();
    verify(baseGameEntity).getId();
    verify(baseGameEntity, atLeast(1)).getPosition();
  }

  @Test
  void testGetEntityLineSegmentIntersections4() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("The One To Ignore");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 vectorA = Vector2.newInstance();
    assertTrue(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>getEntityLineSegmentIntersections(
                baseGameEntityList, "The One To Ignore", vectorA, Vector2.newInstance())
            .isEmpty());
    verify(baseGameEntity).getId();
    verify(baseGameEntity).getPosition();
  }

  @Test
  void testGetEntityLineSegmentIntersections5() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 newInstanceResult = Vector2.newInstance();
    newInstanceResult.add(Float.MAX_VALUE, Float.MAX_VALUE);
    assertEquals(
        1,
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>getEntityLineSegmentIntersections(
                baseGameEntityList, "The One To Ignore", newInstanceResult, Vector2.newInstance())
            .size());
    verify(baseGameEntity).getBoundingRadius();
    verify(baseGameEntity).getId();
    verify(baseGameEntity, atLeast(1)).getPosition();
  }

  @Test
  void testGetEntityLineSegmentIntersections6() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 newInstanceResult = Vector2.newInstance();
    newInstanceResult.add(Float.MAX_VALUE, Float.MAX_VALUE);
    newInstanceResult.add(Float.MAX_VALUE, Float.MAX_VALUE);
    assertTrue(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>getEntityLineSegmentIntersections(
                baseGameEntityList, "The One To Ignore", newInstanceResult, Vector2.newInstance())
            .isEmpty());
    verify(baseGameEntity).getBoundingRadius();
    verify(baseGameEntity).getId();
    verify(baseGameEntity, atLeast(1)).getPosition();
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection() {
    ArrayList<BaseGameEntity> entities = new ArrayList<BaseGameEntity>();
    Vector2 vectorA = Vector2.newInstance();
    assertNull(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>
                getClosestEntityLineSegmentIntersection(
                    entities, "The One To Ignore", vectorA, Vector2.newInstance()));
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection2() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 vectorA = Vector2.newInstance();
    EntitiesRelationship
        .<BaseGameEntity, List<BaseGameEntity>>getClosestEntityLineSegmentIntersection(
            baseGameEntityList, "The One To Ignore", vectorA, Vector2.newInstance());
    verify(baseGameEntity).getBoundingRadius();
    verify(baseGameEntity).getId();
    verify(baseGameEntity, atLeast(1)).getPosition();
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection3() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(0.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 vectorA = Vector2.newInstance();
    assertNull(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>
                getClosestEntityLineSegmentIntersection(
                    baseGameEntityList, "The One To Ignore", vectorA, Vector2.newInstance()));
    verify(baseGameEntity).getBoundingRadius();
    verify(baseGameEntity).getId();
    verify(baseGameEntity, atLeast(1)).getPosition();
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection4() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("The One To Ignore");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 vectorA = Vector2.newInstance();
    assertNull(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>
                getClosestEntityLineSegmentIntersection(
                    baseGameEntityList, "The One To Ignore", vectorA, Vector2.newInstance()));
    verify(baseGameEntity).getId();
    verify(baseGameEntity).getPosition();
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection5() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 newInstanceResult = Vector2.newInstance();
    newInstanceResult.add(Float.MAX_VALUE, Float.MAX_VALUE);
    assertNull(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>
                getClosestEntityLineSegmentIntersection(
                    baseGameEntityList,
                    "The One To Ignore",
                    newInstanceResult,
                    Vector2.newInstance()));
    verify(baseGameEntity).getId();
    verify(baseGameEntity, atLeast(1)).getPosition();
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection6() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 newInstanceResult = Vector2.newInstance();
    newInstanceResult.add(Float.MAX_VALUE, Float.MAX_VALUE);
    newInstanceResult.add(Float.MAX_VALUE, Float.MAX_VALUE);
    assertNull(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>
                getClosestEntityLineSegmentIntersection(
                    baseGameEntityList,
                    "The One To Ignore",
                    newInstanceResult,
                    Vector2.newInstance()));
    verify(baseGameEntity).getId();
    verify(baseGameEntity, atLeast(1)).getPosition();
  }

  /** The closest boundary hit is not necessarily the entity with the nearest center. */
  @Test
  void firstBoundaryHitWinsOverNearestCenter() {
    var nearCenter = mock(BaseGameEntity.class);
    when(nearCenter.getId()).thenReturn("small");
    when(nearCenter.getPosition()).thenReturn(Vector2.valueOf(4, 0));
    when(nearCenter.getBoundingRadius()).thenReturn(1f);
    var nearBoundary = mock(BaseGameEntity.class);
    when(nearBoundary.getId()).thenReturn("large");
    when(nearBoundary.getPosition()).thenReturn(Vector2.valueOf(6, 0));
    when(nearBoundary.getBoundingRadius()).thenReturn(4f);
    assertEquals(nearBoundary, EntitiesRelationship.getClosestEntityLineSegmentIntersection(
        List.of(nearCenter, nearBoundary), "ignored", Vector2.newInstance(),
        Vector2.valueOf(12, 0)));
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection7() {
    ArrayList<BaseGameEntity> entities = new ArrayList<BaseGameEntity>();
    Vector2 vectorA = Vector2.newInstance();
    assertNull(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>
                getClosestEntityLineSegmentIntersection(
                    entities, "The One To Ignore", vectorA, Vector2.newInstance(), 10.0f));
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection8() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 vectorA = Vector2.newInstance();
    EntitiesRelationship
        .<BaseGameEntity, List<BaseGameEntity>>getClosestEntityLineSegmentIntersection(
            baseGameEntityList, "The One To Ignore", vectorA, Vector2.newInstance(), 10.0f);
    verify(baseGameEntity).getBoundingRadius();
    verify(baseGameEntity).getId();
    verify(baseGameEntity, atLeast(1)).getPosition();
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection9() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(0.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 vectorA = Vector2.newInstance();
    assertNull(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>
                getClosestEntityLineSegmentIntersection(
                    baseGameEntityList,
                    "The One To Ignore",
                    vectorA,
                    Vector2.newInstance(),
                    10.0f));
    verify(baseGameEntity).getBoundingRadius();
    verify(baseGameEntity).getId();
    verify(baseGameEntity, atLeast(1)).getPosition();
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection10() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("The One To Ignore");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 vectorA = Vector2.newInstance();
    assertNull(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>
                getClosestEntityLineSegmentIntersection(
                    baseGameEntityList,
                    "The One To Ignore",
                    vectorA,
                    Vector2.newInstance(),
                    10.0f));
    verify(baseGameEntity).getId();
    verify(baseGameEntity).getPosition();
  }

  @Test
  void testIsOverlappedReturnsFalseForEmptyList() {
    BaseGameEntity ob = mock(BaseGameEntity.class);
    when(ob.getPosition()).thenReturn(Vector2.newInstance());
    when(ob.getBoundingRadius()).thenReturn(0.0f);
    assertFalse(
        EntitiesRelationship.<BaseGameEntity, List<BaseGameEntity>>isOverlapped(
            ob, new ArrayList<>()));
  }

  @Test
  void testIsOverlappedReturnsTrueWhenEntitiesAreClose() {
    BaseGameEntity ob = mock(BaseGameEntity.class);
    when(ob.getPosition()).thenReturn(Vector2.newInstance());
    when(ob.getBoundingRadius()).thenReturn(0.0f);
    BaseGameEntity other = mock(BaseGameEntity.class);
    when(other.getPosition()).thenReturn(Vector2.newInstance());
    when(other.getBoundingRadius()).thenReturn(0.0f);
    ArrayList<BaseGameEntity> list = new ArrayList<>();
    list.add(other);
    assertTrue(EntitiesRelationship.<BaseGameEntity, List<BaseGameEntity>>isOverlapped(ob, list));
  }

  @Test
  void testIsOverlappedReturnsFalseWhenEntitiesAreDistant() {
    BaseGameEntity ob = mock(BaseGameEntity.class);
    when(ob.getPosition()).thenReturn(Vector2.newInstance());
    when(ob.getBoundingRadius()).thenReturn(0.0f);
    Vector2 farPos = Vector2.newInstance();
    farPos.set(1000, 0);
    BaseGameEntity other = mock(BaseGameEntity.class);
    when(other.getPosition()).thenReturn(farPos);
    when(other.getBoundingRadius()).thenReturn(0.0f);
    ArrayList<BaseGameEntity> list = new ArrayList<>();
    list.add(other);
    assertFalse(EntitiesRelationship.<BaseGameEntity, List<BaseGameEntity>>isOverlapped(ob, list));
  }

  @Test
  void testIsOverlappedWithCustomMinDistReturnsTrueWhenClose() {
    BaseGameEntity ob = mock(BaseGameEntity.class);
    when(ob.getPosition()).thenReturn(Vector2.newInstance());
    when(ob.getBoundingRadius()).thenReturn(0.0f);
    BaseGameEntity other = mock(BaseGameEntity.class);
    when(other.getPosition()).thenReturn(Vector2.newInstance());
    when(other.getBoundingRadius()).thenReturn(0.0f);
    ArrayList<BaseGameEntity> list = new ArrayList<>();
    list.add(other);
    assertTrue(
        EntitiesRelationship.<BaseGameEntity, List<BaseGameEntity>>isOverlapped(ob, list, 5.0f));
  }

  @Test
  void testTagNeighborsTagsNearbyEntity() {
    BaseGameEntity entity = mock(BaseGameEntity.class);
    when(entity.getPosition()).thenReturn(Vector2.newInstance());
    BaseGameEntity neighbor = mock(BaseGameEntity.class);
    when(neighbor.getPosition()).thenReturn(Vector2.newInstance());
    when(neighbor.getBoundingRadius()).thenReturn(0.0f);
    ArrayList<BaseGameEntity> list = new ArrayList<>();
    list.add(neighbor);
    EntitiesRelationship.<BaseGameEntity, List<BaseGameEntity>>tagNeighbors(entity, list, 10.0f);
    verify(neighbor, times(1)).enableTag(false);
    verify(neighbor, times(1)).enableTag(true);
  }

  @Test
  void testTagNeighborsDoesNotTagDistantEntity() {
    BaseGameEntity entity = mock(BaseGameEntity.class);
    when(entity.getPosition()).thenReturn(Vector2.newInstance());
    Vector2 farPos = Vector2.newInstance();
    farPos.set(1000, 0);
    BaseGameEntity neighbor = mock(BaseGameEntity.class);
    when(neighbor.getPosition()).thenReturn(farPos);
    when(neighbor.getBoundingRadius()).thenReturn(0.0f);
    ArrayList<BaseGameEntity> list = new ArrayList<>();
    list.add(neighbor);
    EntitiesRelationship.<BaseGameEntity, List<BaseGameEntity>>tagNeighbors(entity, list, 10.0f);
    verify(neighbor, times(1)).enableTag(false);
    verify(neighbor, times(0)).enableTag(true);
  }

  @Test
  void testTagNeighborsSkipsSelfEntity() {
    BaseGameEntity entity = mock(BaseGameEntity.class);
    ArrayList<BaseGameEntity> list = new ArrayList<>();
    list.add(entity);
    EntitiesRelationship.<BaseGameEntity, List<BaseGameEntity>>tagNeighbors(entity, list, 10.0f);
    verify(entity, times(0)).enableTag(false);
    verify(entity, times(0)).enableTag(true);
  }

  @Test
  void testConstructorInstantiation() {
    assertDoesNotThrow(() -> new EntitiesRelationship());
  }

  @Test
  void testEnforceNonPenetrationConstraintEntityInOwnList() {
    BaseGameEntity entity = mock(BaseGameEntity.class);
    ArrayList<BaseGameEntity> list = new ArrayList<>();
    list.add(entity);
    assertDoesNotThrow(() -> EntitiesRelationship.enforceNonPenetrationConstraint(entity, list));
  }

  @Test
  void testGetClosestEntityLineSegmentIntersection11() {
    Vector2 newInstanceResult = Vector2.newInstance();
    newInstanceResult.add(Float.MAX_VALUE, Float.MAX_VALUE);
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getBoundingRadius()).thenReturn(10.0f);
    when(baseGameEntity.getId()).thenReturn("42");
    when(baseGameEntity.getPosition()).thenReturn(newInstanceResult);

    ArrayList<BaseGameEntity> baseGameEntityList = new ArrayList<BaseGameEntity>();
    baseGameEntityList.add(baseGameEntity);
    Vector2 vectorA = Vector2.newInstance();
    assertNull(
        EntitiesRelationship
            .<BaseGameEntity, List<BaseGameEntity>>
                getClosestEntityLineSegmentIntersection(
                    baseGameEntityList,
                    "The One To Ignore",
                    vectorA,
                    Vector2.newInstance(),
                    10.0f));
    verify(baseGameEntity).getId();
    verify(baseGameEntity).getPosition();
  }

  @Test
  void testGetGetEntityLineSegmentIntersectionsEntityOutOfRange() {
    BaseGameEntity entity = mock(BaseGameEntity.class);
    when(entity.getId()).thenReturn("not-ignored");
    var pos = Vector2.newInstance();
    pos.set(100.0f, 100.0f);
    when(entity.getPosition()).thenReturn(pos);
    ArrayList<BaseGameEntity> list = new ArrayList<>();
    list.add(entity);
    var result =
        EntitiesRelationship.getGetEntityLineSegmentIntersections(
            list, "ignored", Vector2.newInstance(), Vector2.newInstance(), 10.0f);
    assertTrue(result.isEmpty());
  }

  @Test
  void testGetClosestEntityLineSegmentIntersectionWithMatchingIgnoreId() {
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getId()).thenReturn("ignoreMe");
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());

    ArrayList<BaseGameEntity> list = new ArrayList<>();
    list.add(baseGameEntity);
    assertNull(
        EntitiesRelationship.getClosestEntityLineSegmentIntersection(
            list, "ignoreMe", Vector2.newInstance(), Vector2.newInstance(), 10.0f));
  }
}

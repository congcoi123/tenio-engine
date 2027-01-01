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

import com.tenio.engine.physic2d.common.InvertedAabbBox2D;
import java.util.ArrayList;
import java.util.List;

/**
 * This class is used to define a cell containing a list of pointers to
 * entities.
 */
class Cell<T> {

    /**
     * All the entities inhabiting this cell.
     */
    public final List<T> members;
    /**
     * The cell's bounding box (it's inverted because the Window's default
     * co-ordinate system has a y-axis that increases as it descends).
     */
    public final InvertedAabbBox2D bbox;

    public Cell(float left, float top, float right, float bottom) {
        this.members = new ArrayList<>();
        bbox = InvertedAabbBox2D.valueOf(left, top, right, bottom);
    }
}

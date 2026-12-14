package com.fillgh.taorai
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*
class CountingEngineTest {
    private fun pattern(n: Int, count: Int, vertical: Boolean): IntArray {
        val pitch=n.toDouble()/(count+1)
        return IntArray(n*n) { i ->
            val p=if(vertical) i%n else i/n
            val nearest=(p/pitch).roundToInt().coerceIn(1,count)*pitch
            val d=abs(p-nearest)
            val g=(25+190*exp(-d*d/(pitch*pitch*.018))).roundToInt()
            (255 shl 24) or (g shl 16) or (g shl 8) or g
        }
    }
    @Test fun cleanVertical() {
        val r=CountingEngine.analyze(480,pattern(480,20,true))
        assertNotNull(r); assertEquals(20,r!!.marks.size); assertTrue(r.score in 0..80)
        assertTrue(r.marks.zipWithNext().all { (a,b) -> a.x<b.x })
    }
    @Test fun cleanHorizontal() {
        val r=CountingEngine.analyze(480,pattern(480,20,false))
        assertNotNull(r); assertEquals(20,r!!.marks.size)
        assertTrue(r.marks.zipWithNext().all { (a,b) -> a.y<b.y })
    }
    @Test fun blankAbstains() { assertNull(CountingEngine.analyze(480,IntArray(480*480){0xff777777.toInt()})) }
    @Test fun ambiguousGridAbstains() {
        val a=pattern(480,20,true); val b=pattern(480,20,false)
        val p=IntArray(a.size){i ->
            val g=((a[i] and 255)+(b[i] and 255))/2
            (255 shl 24) or (g shl 16) or (g shl 8) or g
        }
        assertNull(CountingEngine.analyze(480,p))
    }
    @Test fun invalidInputAbstains() { assertNull(CountingEngine.analyze(100,IntArray(99))) }
}

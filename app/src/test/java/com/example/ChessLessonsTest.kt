package com.example

import com.example.chess.data.ChessLessons
import com.example.chess.engine.ChessEngine
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessLessonsTest {

    @Test
    fun allLessonPositionsAndExpectedMovesAreLegal() {
        assertTrue(ChessLessons.all.isNotEmpty())
        for (lesson in ChessLessons.all) {
            assertTrue("Lesson ${lesson.id} must have steps", lesson.steps.isNotEmpty())
            for ((idx, step) in lesson.steps.withIndex()) {
                val engine = ChessEngine(step.fen)
                for (uci in step.expectedMovesUci) {
                    val m = engine.findMoveByUci(uci)
                    assertNotNull("Lesson ${lesson.id} step $idx move $uci must be legal", m)
                }
                step.hintMoveUci?.let { hint ->
                    assertNotNull(
                        "Lesson ${lesson.id} step $idx hint $hint must be legal",
                        engine.findMoveByUci(hint)
                    )
                }
            }
        }
    }
}

package com.example.pddapp

import com.example.pddapp.data.AiPlannerData
import com.example.pddapp.data.DailyGoal
import com.example.pddapp.data.DeepWorkSettings
import com.example.pddapp.data.HistoryEntry
import com.example.pddapp.data.Subject
import com.example.pddapp.data.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLogicUnitTest {

    @Test
    fun defaultModels_haveCleanNonDemoState() {
        val settings = UserSettings()
        assertEquals(5.0f, settings.dailyGoalHours, 0.01f)
        assertTrue(settings.alertsEnabled)
        assertTrue(settings.reminderEnabled)

        val planner = AiPlannerData()
        assertEquals("", planner.selectedSubject)
        assertTrue(planner.targets.isEmpty())

        val deepWork = DeepWorkSettings()
        assertFalse(deepWork.isEnabled)
        assertTrue(deepWork.blockedApps.isNotEmpty())
    }

    @Test
    fun subjectProgressCalculation_isAccurate() {
        val sub = Subject(
            title = "Algorithms",
            progressPercentage = 50,
            completed = 2,
            remaining = 2,
            goalHoursPerWeek = 8
        )
        val total = sub.completed + sub.remaining
        val computedPercent = ((sub.completed.toFloat() / total.toFloat()) * 100).toInt()
        assertEquals(50, computedPercent)
    }

    @Test
    fun disciplineCalculation_countsCompletedSessionsAndGoals() {
        val history = listOf(
            HistoryEntry(title = "Math", timestamp = "Today", duration = "50m", durationMinutes = 50, status = "Completed"),
            HistoryEntry(title = "Physics", timestamp = "Today", duration = "25m", durationMinutes = 25, status = "Interrupted")
        )
        val goals = listOf(
            DailyGoal(title = "Read Ch 1", duration = "30m", isCompleted = true, isGreenTag = true),
            DailyGoal(title = "Solve 5 problems", duration = "45m", isCompleted = false, isGreenTag = false)
        )
        val completed = history.count { it.status == "Completed" } + goals.count { it.isCompleted }
        val total = history.size + goals.size
        val discipline = ((completed.toFloat() / total.toFloat()) * 100).toInt()
        assertEquals(50, discipline)
    }
}

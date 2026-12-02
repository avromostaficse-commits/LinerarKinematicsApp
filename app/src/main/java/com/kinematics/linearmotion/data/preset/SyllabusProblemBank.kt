package com.kinematics.linearmotion.data.preset

import com.kinematics.linearmotion.domain.model.SuvatInput

enum class QuizCategory(val label: String) {
    ALL("All Topics"),
    ACCELERATION("Acceleration"),
    BRAKING("Braking"),
    FREE_FALL("Free Fall"),
    REVERSAL("Reversal"),
    TRANSPORT("Transport")
}

enum class TargetQuantity(val symbol: String, val unit: String) {
    DISPLACEMENT("s", "m"),
    INITIAL_VELOCITY("u", "m/s"),
    FINAL_VELOCITY("v", "m/s"),
    ACCELERATION("a", "m/s²"),
    TIME("t", "s")
}

data class KinematicsQuizQuestion(
    val id: Int,
    val category: QuizCategory,
    val difficulty: String,
    val prompt: String,
    val hint: String,
    val input: SuvatInput,
    val target: TargetQuantity
)

object SyllabusProblemBank {
    val questions: List<KinematicsQuizQuestion> = listOf(
        KinematicsQuizQuestion(
            id = 1,
            category = QuizCategory.ACCELERATION,
            difficulty = "Easy",
            prompt = "A commuter train accelerates uniformly from rest to 24 m/s over a distance of 144 m. Calculate its acceleration a.",
            hint = "Use v² = u² + 2as with u = 0 m/s.",
            input = SuvatInput(displacement = 144.0, initialVelocity = 0.0, finalVelocity = 24.0),
            target = TargetQuantity.ACCELERATION
        ),
        KinematicsQuizQuestion(
            id = 2,
            category = QuizCategory.ACCELERATION,
            difficulty = "Easy",
            prompt = "A sprinter starts from rest and accelerates at 2.5 m/s² for 4.0 s. How far s does the sprinter travel?",
            hint = "Apply s = ut + ½at² with u = 0 m/s.",
            input = SuvatInput(initialVelocity = 0.0, acceleration = 2.5, time = 4.0),
            target = TargetQuantity.DISPLACEMENT
        ),
        KinematicsQuizQuestion(
            id = 3,
            category = QuizCategory.ACCELERATION,
            difficulty = "Medium",
            prompt = "A cyclist speeds up uniformly from 6.0 m/s to 14 m/s over 4.0 s. Calculate the displacement s covered.",
            hint = "Use s = ½(u + v)t.",
            input = SuvatInput(initialVelocity = 6.0, finalVelocity = 14.0, time = 4.0),
            target = TargetQuantity.DISPLACEMENT
        ),
        KinematicsQuizQuestion(
            id = 4,
            category = QuizCategory.BRAKING,
            difficulty = "Easy",
            prompt = "A car traveling at 25 m/s brakes uniformly at -5.0 m/s² until coming to rest. What stopping distance s does it cover?",
            hint = "Set v = 0 m/s and apply s = (v² - u²) / (2a).",
            input = SuvatInput(initialVelocity = 25.0, finalVelocity = 0.0, acceleration = -5.0),
            target = TargetQuantity.DISPLACEMENT
        ),
        KinematicsQuizQuestion(
            id = 5,
            category = QuizCategory.BRAKING,
            difficulty = "Medium",
            prompt = "A high-speed train moving at 40 m/s decelerates uniformly to a halt over 400 m. Find its acceleration a.",
            hint = "Use v² = u² + 2as with v = 0 m/s.",
            input = SuvatInput(displacement = 400.0, initialVelocity = 40.0, finalVelocity = 0.0),
            target = TargetQuantity.ACCELERATION
        ),
        KinematicsQuizQuestion(
            id = 6,
            category = QuizCategory.BRAKING,
            difficulty = "Medium",
            prompt = "A delivery truck slows uniformly from 22 m/s to 6.0 m/s over a 70 m zone. How long t does this take?",
            hint = "Rearrange s = ½(u + v)t for t.",
            input = SuvatInput(displacement = 70.0, initialVelocity = 22.0, finalVelocity = 6.0),
            target = TargetQuantity.TIME
        ),
        KinematicsQuizQuestion(
            id = 7,
            category = QuizCategory.FREE_FALL,
            difficulty = "Easy",
            prompt = "A stone is dropped from rest off a 44.1 m bridge (a = -9.8 m/s², s = -44.1 m). How long t does it take to hit the water?",
            hint = "Use s = ut + ½at² with u = 0 and downward as negative.",
            input = SuvatInput(displacement = -44.1, initialVelocity = 0.0, acceleration = -9.8),
            target = TargetQuantity.TIME
        ),
        KinematicsQuizQuestion(
            id = 8,
            category = QuizCategory.FREE_FALL,
            difficulty = "Medium",
            prompt = "A ball is thrown straight upward at 19.6 m/s (a = -9.8 m/s²). What maximum height s above launch does it reach?",
            hint = "At the apex, v = 0 m/s; use v² = u² + 2as.",
            input = SuvatInput(initialVelocity = 19.6, finalVelocity = 0.0, acceleration = -9.8),
            target = TargetQuantity.DISPLACEMENT
        ),
        KinematicsQuizQuestion(
            id = 9,
            category = QuizCategory.FREE_FALL,
            difficulty = "Easy",
            prompt = "A sensor package is released from rest from a hovering drone (a = -9.8 m/s²) and falls for 4.0 s. Find its velocity v (signed).",
            hint = "Use v = u + at with u = 0 m/s.",
            input = SuvatInput(initialVelocity = 0.0, acceleration = -9.8, time = 4.0),
            target = TargetQuantity.FINAL_VELOCITY
        ),
        KinematicsQuizQuestion(
            id = 10,
            category = QuizCategory.REVERSAL,
            difficulty = "Medium",
            prompt = "A glider enters a headwind at u = 12 m/s and experiences a = -4.0 m/s² for t = 6.0 s. Find its net displacement s.",
            hint = "Apply s = ut + ½at² directly; the glider returns to its origin.",
            input = SuvatInput(initialVelocity = 12.0, acceleration = -4.0, time = 6.0),
            target = TargetQuantity.DISPLACEMENT
        ),
        KinematicsQuizQuestion(
            id = 11,
            category = QuizCategory.REVERSAL,
            difficulty = "Medium",
            prompt = "A lab cart moving at u = 9.0 m/s undergoes a constant opposing force producing a = -3.0 m/s² for 5.0 s. What is its final velocity v?",
            hint = "Use v = u + at; the negative sign indicates reversed direction.",
            input = SuvatInput(initialVelocity = 9.0, acceleration = -3.0, time = 5.0),
            target = TargetQuantity.FINAL_VELOCITY
        ),
        KinematicsQuizQuestion(
            id = 12,
            category = QuizCategory.REVERSAL,
            difficulty = "Hard",
            prompt = "A magnetic puck reverses direction from u = 8.0 m/s to v = -12 m/s under constant acceleration a = -4.0 m/s². Find the elapsed time t.",
            hint = "Use t = (v - u) / a, keeping track of signs.",
            input = SuvatInput(initialVelocity = 8.0, finalVelocity = -12.0, acceleration = -4.0),
            target = TargetQuantity.TIME
        ),
        KinematicsQuizQuestion(
            id = 13,
            category = QuizCategory.TRANSPORT,
            difficulty = "Easy",
            prompt = "An aircraft accelerates from 10 m/s at 3.2 m/s² for 15 s before liftoff. Calculate its liftoff speed v.",
            hint = "Use v = u + at.",
            input = SuvatInput(initialVelocity = 10.0, acceleration = 3.2, time = 15.0),
            target = TargetQuantity.FINAL_VELOCITY
        ),
        KinematicsQuizQuestion(
            id = 14,
            category = QuizCategory.TRANSPORT,
            difficulty = "Hard",
            prompt = "A test sled accelerates at 12 m/s² for 6.0 s, reaching 90 m/s. What was its initial entry speed u?",
            hint = "Rearrange v = u + at to u = v - at.",
            input = SuvatInput(finalVelocity = 90.0, acceleration = 12.0, time = 6.0),
            target = TargetQuantity.INITIAL_VELOCITY
        ),
        KinematicsQuizQuestion(
            id = 15,
            category = QuizCategory.TRANSPORT,
            difficulty = "Hard",
            prompt = "A subway train enters a station platform and travels 180 m in 12 s before stopping smoothly (v = 0 m/s). Find its platform entry speed u.",
            hint = "Use s = ½(u + v)t with v = 0 m/s.",
            input = SuvatInput(displacement = 180.0, finalVelocity = 0.0, time = 12.0),
            target = TargetQuantity.INITIAL_VELOCITY
        )
    )
}
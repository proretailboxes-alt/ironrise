package com.example.data

import com.example.data.model.EquipmentType
import com.example.data.model.ExerciseCategory
import com.example.data.model.StatAttribute

data class ExerciseDefinition(
    val id: String,
    val name: String,
    val category: ExerciseCategory,
    val equipment: EquipmentType,
    val focusStat: StatAttribute,
    val baseSets: Int,
    val baseReps: Int,
    val isTimed: Boolean = false,
    val restSeconds: Int = 60,
    val avoidForInjuries: Set<String> = emptySet(),
    val targetMuscles: String,
    val instructions: List<String>,
    val painNote: String = "Stop immediately if you feel sharp pain, numbness, or joint pinching."
)

data class PrepMovement(
    val id: String,
    val name: String,
    val durationLabel: String,
    val durationSeconds: Int,
    val cue: String,
    val isWarmup: Boolean
)

object ExerciseLibrary {

    val allExercises: List<ExerciseDefinition> = listOf(
        // PUSH
        ExerciseDefinition(
            id = "push_incline_pushup",
            name = "Incline Tempo Push-Ups",
            category = ExerciseCategory.PUSH,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 10,
            restSeconds = 60,
            avoidForInjuries = setOf("wrist"),
            targetMuscles = "Chest, Shoulders, Triceps",
            instructions = listOf(
                "Place hands slightly wider than shoulders on a sturdy bench or wall.",
                "Lower your chest smoothly over 2 seconds while keeping ribs braced.",
                "Press back up to full extension without flaring elbows past 45 degrees."
            )
        ),
        ExerciseDefinition(
            id = "push_standard_pushup",
            name = "Controlled Floor Push-Ups",
            category = ExerciseCategory.PUSH,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 12,
            restSeconds = 60,
            avoidForInjuries = setOf("shoulder", "wrist"),
            targetMuscles = "Chest, Front Delts, Triceps",
            instructions = listOf(
                "Set a rigid plank from head to heels with hands directly under shoulders.",
                "Bend elbows at a 45-degree angle until chest hovers just above the floor.",
                "Drive palms into the floor to return cleanly to the top."
            )
        ),
        ExerciseDefinition(
            id = "push_db_floor_press",
            name = "Dumbbell Floor Press",
            category = ExerciseCategory.PUSH,
            equipment = EquipmentType.DUMBBELLS,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 10,
            restSeconds = 75,
            avoidForInjuries = emptySet(),
            targetMuscles = "Chest, Triceps (Shoulder-Friendly)",
            instructions = listOf(
                "Lie flat on the floor with knees bent and dumbbells held above your chest.",
                "Lower elbows gently until upper arms touch the floor, pausing briefly.",
                "Press weights back together without locking elbows aggressively."
            )
        ),
        ExerciseDefinition(
            id = "push_db_shoulder_press",
            name = "Seated Dumbbell Overhead Press",
            category = ExerciseCategory.PUSH,
            equipment = EquipmentType.DUMBBELLS,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 10,
            restSeconds = 75,
            avoidForInjuries = setOf("shoulder"),
            targetMuscles = "Shoulders, Upper Chest, Triceps",
            instructions = listOf(
                "Sit upright with core braced and dumbbells held at ear level.",
                "Press weights upward in a slight arc until arms are overhead.",
                "Lower slowly with control back to starting height."
            )
        ),
        ExerciseDefinition(
            id = "push_gym_chest_press",
            name = "Neutral-Grip Machine Chest Press",
            category = ExerciseCategory.PUSH,
            equipment = EquipmentType.GYM,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 4,
            baseReps = 10,
            restSeconds = 75,
            avoidForInjuries = emptySet(),
            targetMuscles = "Chest, Triceps, Front Delts",
            instructions = listOf(
                "Adjust seat height so handles align with mid-chest and pin shoulder blades back.",
                "Press handles forward smoothly without shrugging your shoulders.",
                "Return along a 2-second eccentric until a light chest stretch is felt."
            )
        ),

        // PULL
        ExerciseDefinition(
            id = "pull_prone_yt",
            name = "Prone Y-T Upper Back Raises",
            category = ExerciseCategory.PULL,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 12,
            restSeconds = 45,
            avoidForInjuries = emptySet(),
            targetMuscles = "Mid-Back, Rear Delts, Posture",
            instructions = listOf(
                "Lie face down with forehead resting lightly and arms extended in a Y shape.",
                "Lift thumbs upward by squeezing shoulder blades down and back.",
                "Pause 1 second at the top, lower smoothly, then repeat in a T position."
            )
        ),
        ExerciseDefinition(
            id = "pull_towel_row",
            name = "Isometric Doorframe / Table Row",
            category = ExerciseCategory.PULL,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 10,
            restSeconds = 60,
            avoidForInjuries = setOf("wrist"),
            targetMuscles = "Lats, Rhomboids, Biceps",
            instructions = listOf(
                "Grip a sturdy edge or anchor securely with feet planted forward.",
                "Keep your body straight like an inverted plank and pull chest toward hands.",
                "Lower smoothly while keeping shoulders packed away from ears."
            )
        ),
        ExerciseDefinition(
            id = "pull_db_row",
            name = "Chest-Supported Dumbbell Row",
            category = ExerciseCategory.PULL,
            equipment = EquipmentType.DUMBBELLS,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 12,
            restSeconds = 60,
            avoidForInjuries = emptySet(),
            targetMuscles = "Upper Back, Lats, Biceps",
            instructions = listOf(
                "Hinge forward or rest chest on an incline bench with dumbbells hanging straight.",
                "Drive elbows back toward your hips, pausing 1 second at the peak.",
                "Lower weights smoothly until arms reach full stretch."
            )
        ),
        ExerciseDefinition(
            id = "pull_gym_lat_pulldown",
            name = "Wide-Grip Lat Pulldown",
            category = ExerciseCategory.PULL,
            equipment = EquipmentType.GYM,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 4,
            baseReps = 10,
            restSeconds = 75,
            avoidForInjuries = setOf("shoulder"),
            targetMuscles = "Lats, Mid-Back, Biceps",
            instructions = listOf(
                "Grip the bar just outside shoulder width and lock thighs under the pad.",
                "Pull elbows down toward your sides until the bar reaches upper chest.",
                "Control the bar back up without letting your torso swing."
            )
        ),
        ExerciseDefinition(
            id = "pull_gym_cable_facepull",
            name = "Cable Face Pulls",
            category = ExerciseCategory.PULL,
            equipment = EquipmentType.GYM,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 15,
            restSeconds = 45,
            avoidForInjuries = emptySet(),
            targetMuscles = "Rear Delts, Rotator Cuff, Upper Back",
            instructions = listOf(
                "Set rope attachment at upper chest height and grip with thumbs pointing back.",
                "Pull the rope toward your forehead while separating the handles.",
                "Hold the squeeze for 1 second, then extend arms cleanly."
            )
        ),

        // LEGS
        ExerciseDefinition(
            id = "legs_glute_bridge",
            name = "Single-Leg / Marching Glute Bridge",
            category = ExerciseCategory.LEGS,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 12,
            restSeconds = 60,
            avoidForInjuries = emptySet(),
            targetMuscles = "Glutes, Hamstrings (Knee-Friendly)",
            instructions = listOf(
                "Lie on your back with knees bent, feet flat hip-width apart.",
                "Drive through your heels to lift hips until torso forms a straight line.",
                "Squeeze glutes at the top for 1 second, then lower under control."
            )
        ),
        ExerciseDefinition(
            id = "legs_split_squat",
            name = "Bodyweight Split Squat",
            category = ExerciseCategory.LEGS,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.AGILITY,
            baseSets = 3,
            baseReps = 10,
            restSeconds = 60,
            avoidForInjuries = setOf("knee", "ankle"),
            targetMuscles = "Quads, Glutes, Hip Stability",
            instructions = listOf(
                "Take a staggered stance with torso tall and front foot planted firmly.",
                "Lower your back knee vertically toward the floor with controlled tempo.",
                "Push through the front mid-foot to stand back up smoothly."
            )
        ),
        ExerciseDefinition(
            id = "legs_db_rdl",
            name = "Dumbbell Romanian Deadlift",
            category = ExerciseCategory.LEGS,
            equipment = EquipmentType.DUMBBELLS,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 10,
            restSeconds = 75,
            avoidForInjuries = setOf("lower back", "back"),
            targetMuscles = "Hamstrings, Glutes, Posterior Chain",
            instructions = listOf(
                "Hold dumbbells in front of thighs with soft knees and flat neutral spine.",
                "Push hips straight back until dumbbells pass mid-shin and hamstrings load.",
                "Drive hips forward to stand tall without arching your lower back."
            )
        ),
        ExerciseDefinition(
            id = "legs_db_goblet_squat",
            name = "Dumbbell Goblet Squat",
            category = ExerciseCategory.LEGS,
            equipment = EquipmentType.DUMBBELLS,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 3,
            baseReps = 10,
            restSeconds = 75,
            avoidForInjuries = setOf("knee", "ankle"),
            targetMuscles = "Quads, Glutes, Core",
            instructions = listOf(
                "Cup one dumbbell vertically against your chest with elbows tucked down.",
                "Sit hips down between your knees while keeping heels flat on the floor.",
                "Drive evenly through both feet back to standing."
            )
        ),
        ExerciseDefinition(
            id = "legs_gym_leg_press",
            name = "Controlled Leg Press",
            category = ExerciseCategory.LEGS,
            equipment = EquipmentType.GYM,
            focusStat = StatAttribute.STRENGTH,
            baseSets = 4,
            baseReps = 10,
            restSeconds = 90,
            avoidForInjuries = setOf("knee"),
            targetMuscles = "Quads, Glutes",
            instructions = listOf(
                "Place feet shoulder-width apart on the sled with lower back flat on the pad.",
                "Lower the sled smoothly until knees reach about 90 degrees.",
                "Press back up without locking knees fully at the top."
            )
        ),

        // CORE
        ExerciseDefinition(
            id = "core_dead_bug",
            name = "Dead Bug Core Brace",
            category = ExerciseCategory.CORE,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.AGILITY,
            baseSets = 3,
            baseReps = 12,
            restSeconds = 45,
            avoidForInjuries = emptySet(),
            targetMuscles = "Deep Core, Spine Stability",
            instructions = listOf(
                "Lie on your back with knees bent 90 degrees and arms reaching straight up.",
                "Press lower back gently into the floor and extend opposite arm and leg.",
                "Exhale slowly as you return to center before switching sides."
            )
        ),
        ExerciseDefinition(
            id = "core_forearm_plank",
            name = "Forearm Plank Hold",
            category = ExerciseCategory.CORE,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.STAMINA,
            baseSets = 3,
            baseReps = 35,
            isTimed = true,
            restSeconds = 45,
            avoidForInjuries = setOf("shoulder"),
            targetMuscles = "Abs, Obliques, Shoulders",
            instructions = listOf(
                "Set elbows directly beneath shoulders and brace glutes and quads.",
                "Keep a flat line from ear to ankle without letting hips sag.",
                "Breathe steadily through your nose for the full hold duration."
            )
        ),
        ExerciseDefinition(
            id = "core_bird_dog",
            name = "Bird-Dog Anti-Rotation",
            category = ExerciseCategory.CORE,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.AGILITY,
            baseSets = 3,
            baseReps = 10,
            restSeconds = 45,
            avoidForInjuries = setOf("wrist"),
            targetMuscles = "Lower Back, Glutes, Core",
            instructions = listOf(
                "Start on hands and knees with wrists under shoulders and spine neutral.",
                "Reach right arm forward and left leg straight back without twisting hips.",
                "Pause 2 seconds at full extension, then alternate smoothly."
            )
        ),
        ExerciseDefinition(
            id = "core_db_suitcase_carry",
            name = "Single-Arm Suitcase Carry",
            category = ExerciseCategory.CORE,
            equipment = EquipmentType.DUMBBELLS,
            focusStat = StatAttribute.STAMINA,
            baseSets = 3,
            baseReps = 35,
            isTimed = true,
            restSeconds = 50,
            avoidForInjuries = emptySet(),
            targetMuscles = "Obliques, Grip, Posture",
            instructions = listOf(
                "Hold a dumbbell at one side while standing completely upright.",
                "Walk slowly with controlled steps, resisting any sideways lean.",
                "Switch hands halfway or alternate arms each set."
            )
        ),

        // CARDIO
        ExerciseDefinition(
            id = "cardio_march_intervals",
            name = "Brisk High-Knee March Intervals",
            category = ExerciseCategory.CARDIO,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.STAMINA,
            baseSets = 4,
            baseReps = 45,
            isTimed = true,
            restSeconds = 30,
            avoidForInjuries = emptySet(),
            targetMuscles = "Cardio Engine, Hip Flexors",
            instructions = listOf(
                "Stand tall and pump arms briskly as you drive knees rhythmically.",
                "Keep landings quiet and soft on the balls of your feet.",
                "Maintain an athletic, sustainable pace throughout the interval."
            )
        ),
        ExerciseDefinition(
            id = "cardio_shadowbox",
            name = "Shadowboxing Rhythm Rounds",
            category = ExerciseCategory.CARDIO,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.AGILITY,
            baseSets = 4,
            baseReps = 45,
            isTimed = true,
            restSeconds = 30,
            avoidForInjuries = setOf("shoulder"),
            targetMuscles = "Conditioning, Footwork, Shoulders",
            instructions = listOf(
                "Adopt a balanced stance with knees soft and hands guarding your chin.",
                "Throw crisp light combinations while shifting weight smoothly.",
                "Keep breathing relaxed and steady between bursts."
            )
        ),
        ExerciseDefinition(
            id = "cardio_skater_steps",
            name = "Lateral Skater Steps",
            category = ExerciseCategory.CARDIO,
            equipment = EquipmentType.NONE,
            focusStat = StatAttribute.AGILITY,
            baseSets = 3,
            baseReps = 35,
            isTimed = true,
            restSeconds = 40,
            avoidForInjuries = setOf("knee", "ankle"),
            targetMuscles = "Glutes, Agility, Conditioning",
            instructions = listOf(
                "Step or bound laterally from left foot to right foot with soft knees.",
                "Stick each landing for a split second before gliding back.",
                "Keep chest lifted and swing arms naturally for balance."
            )
        ),
        ExerciseDefinition(
            id = "cardio_gym_erg",
            name = "Stationary Bike / Rower Intervals",
            category = ExerciseCategory.CARDIO,
            equipment = EquipmentType.GYM,
            focusStat = StatAttribute.STAMINA,
            baseSets = 4,
            baseReps = 60,
            isTimed = true,
            restSeconds = 45,
            avoidForInjuries = emptySet(),
            targetMuscles = "Aerobic Capacity, Legs, Back",
            instructions = listOf(
                "Set resistance to a moderate level where you can hold strong cadence.",
                "Push at a brisk 7/10 effort during the work interval.",
                "Spin lightly or rest smoothly during recovery intervals."
            )
        )
    )

    val warmupMovements: List<PrepMovement> = listOf(
        PrepMovement(
            id = "warmup_shoulders",
            name = "Shoulder Circles & Chest Openers",
            durationLabel = "45 sec",
            durationSeconds = 45,
            cue = "Roll shoulders smoothly backward and open arms wide across your chest.",
            isWarmup = true
        ),
        PrepMovement(
            id = "warmup_hinge",
            name = "Hip Hinges & Easy March",
            durationLabel = "45 sec",
            durationSeconds = 45,
            cue = "Warm up hips and ankles with gentle bodyweight hinges and marching steps.",
            isWarmup = true
        )
    )

    val cooldownMovements: List<PrepMovement> = listOf(
        PrepMovement(
            id = "cooldown_chest",
            name = "Chest & Upper Back Stretch",
            durationLabel = "40 sec",
            durationSeconds = 40,
            cue = "Slow deep nasal breaths—4 seconds in, 6 seconds out—releasing shoulder tension.",
            isWarmup = false
        ),
        PrepMovement(
            id = "cooldown_hamstring",
            name = "Hamstring & Hip Flexor Release",
            durationLabel = "40 sec",
            durationSeconds = 40,
            cue = "Ease gently into a mild stretch; never force end-range discomfort.",
            isWarmup = false
        )
    )
}

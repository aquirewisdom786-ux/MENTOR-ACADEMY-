package com.example.data.model

data class MethodologyStage(
    val number: Int,
    val title: String,
    val subtitle: String,
    val description: String,
    val learnerAction: String
)

data class ObjectivePillar(
    val title: String,
    val description: String
)

data class CourseSeed(
    val id: String,
    val title: String,
    val code: String,
    val category: String,
    val summary: String,
    val description: String,
    val topics: List<String>,
    val level: String,
    val durationLabel: String
)

object AcademyCatalog {
    const val ACADEMY_NAME = "MENTOR ACADEMY"
    const val BOOTSTRAP_ADMIN_EMAIL = "mrbhurgri786@gmail.com"
    val BOOTSTRAP_ADMIN_EMAILS = setOf(
        "mrbhurgri786@gmail.com",
        "frinsight.official@gmail.com"
    )
    const val OFFICIAL_SLOGAN = "WE DON'T JUST TEACH — WE TEACH YOU HOW TO LEARN."
    const val SECONDARY_STATEMENT = "Think Beyond Books. Learn Beyond Classrooms."
    const val HERO_HEADING = "Education That Develops Independent Thinkers."
    const val HERO_DESCRIPTION =
        "At Mentor Academy, we don't just teach students what to learn. We teach them how to learn, think, explore and apply knowledge in real life."

    const val MISSION =
        "To develop independent learners, critical thinkers, problem solvers and confident individuals through conceptual learning and practical education."
    const val VISION =
        "To create an educational environment where students learn how to think, understand, explore and solve problems independently."

    val ABOUT_INTRO =
        "Mentor Academy is a modern educational institution committed to conceptual clarity, disciplined inquiry, and lifelong learning habits. Rather than encouraging rote memorization, we equip every learner with structured thinking frameworks that transfer smoothly from classroom exercises to real-world challenges."

    val TEACHING_PHILOSOPHY =
        "Every student can become a confident, self-directed learner when taught the method behind mastery. Our educators act as mentors—guiding curiosity, strengthening foundational reasoning, and turning passive listening into active discovery."

    val EDUCATIONAL_OBJECTIVES = listOf(
        ObjectivePillar(
            title = "Concept-Based Learning",
            description = "Build deep, lasting understanding of core principles before moving to advanced applications or exams."
        ),
        ObjectivePillar(
            title = "Critical Thinking",
            description = "Train students to ask thoughtful questions, analyze evidence, and evaluate multiple paths to a solution."
        ),
        ObjectivePillar(
            title = "Independent Learning",
            description = "Develop study habits, note-taking strategies, and self-assessment skills for lifelong academic confidence."
        ),
        ObjectivePillar(
            title = "Practical Application",
            description = "Bridge classroom theory with everyday problem solving, clear communication, and modern digital fluency."
        )
    )

    val WHY_CHOOSE_ITEMS = listOf(
        ObjectivePillar(
            title = "Structured Six-Stage Model",
            description = "Every lesson moves purposefully from curiosity to real-world mastery and self-improvement."
        ),
        ObjectivePillar(
            title = "Focused Core Disciplines",
            description = "Strong foundations in English, Mathematics, Chemistry, and Computer Education."
        ),
        ObjectivePillar(
            title = "Guided Mentorship",
            description = "Educators track individual progress, deliver constructive feedback, and nurture confidence."
        ),
        ObjectivePillar(
            title = "Digital LMS Experience",
            description = "Lessons, study materials, assignments, quizzes, and performance insights united in one portal."
        )
    )

    val METHODOLOGY_STAGES = listOf(
        MethodologyStage(
            number = 1,
            title = "THINK",
            subtitle = "Develop Curiosity",
            description = "Spark inquiry with real-world questions before introducing formal definitions.",
            learnerAction = "Observe the problem, question assumptions, and predict outcomes."
        ),
        MethodologyStage(
            number = 2,
            title = "UNDERSTAND",
            subtitle = "Grasp the Concept",
            description = "Unpack the 'why' behind every rule, formula, and grammatical structure.",
            learnerAction = "Explain the core idea in your own words with visual clarity."
        ),
        MethodologyStage(
            number = 3,
            title = "EXPLORE",
            subtitle = "Connect With Real Life",
            description = "Link classroom concepts directly to science, language, technology, and daily decisions.",
            learnerAction = "Discover examples outside the textbook and test new connections."
        ),
        MethodologyStage(
            number = 4,
            title = "PRACTICE",
            subtitle = "Apply Knowledge",
            description = "Reinforce comprehension through guided exercises, projects, and hands-on tasks.",
            learnerAction = "Solve structured problems and complete assignments independently."
        ),
        MethodologyStage(
            number = 5,
            title = "EVALUATE",
            subtitle = "Check Understanding",
            description = "Measure genuine mastery using objective quizzes, feedback, and reflective review.",
            learnerAction = "Identify conceptual gaps accurately and review explanations."
        ),
        MethodologyStage(
            number = 6,
            title = "IMPROVE",
            subtitle = "Build Independence",
            description = "Turn feedback into action so every learner grows stronger and more self-reliant.",
            learnerAction = "Refine study habits and approach the next challenge with confidence."
        )
    )

    val CORE_COURSES = listOf(
        CourseSeed(
            id = "english_language",
            title = "English Language",
            code = "ENG-101",
            category = "Languages",
            summary = "Build fluent speaking, crisp writing, strong grammar, and confident communication skills.",
            description = "A concept-first English program focused on clear expression rather than memorized rules. Learners practice active speaking, purposeful reading, structured writing, and everyday academic communication.",
            topics = listOf(
                "Grammar",
                "Spoken English",
                "Vocabulary",
                "Reading and Writing",
                "Communication Skills"
            ),
            level = "Foundation to Intermediate",
            durationLabel = "12 Weeks"
        ),
        CourseSeed(
            id = "mathematics",
            title = "Mathematics",
            code = "MATH-101",
            category = "Quantitative",
            summary = "Master numerical reasoning, fractions, percentages, ratios, and practical problem solving.",
            description = "Designed to remove math anxiety through step-by-step conceptual visualization. Students learn why mathematical methods work so they can solve unfamiliar problems logically and accurately.",
            topics = listOf(
                "Basic Mathematics",
                "Fractions",
                "Decimals",
                "Percentages",
                "Ratios",
                "Logical Reasoning",
                "Problem Solving"
            ),
            level = "Foundation to Intermediate",
            durationLabel = "14 Weeks"
        ),
        CourseSeed(
            id = "chemistry",
            title = "Chemistry",
            code = "CHEM-101",
            category = "Sciences",
            summary = "Understand matter, atomic structure, the mole concept, and real-world chemical reactions.",
            description = "An engaging introduction to chemical thinking that connects macroscopic phenomena to atomic behavior. Students explore states of matter, balanced equations, and quantitative chemistry.",
            topics = listOf(
                "Introduction to Chemistry",
                "Matter and Its States",
                "Atomic Structure",
                "Mole Concept",
                "Chemical Reactions"
            ),
            level = "Secondary Foundation",
            durationLabel = "12 Weeks"
        ),
        CourseSeed(
            id = "computer_education",
            title = "Computer Education",
            code = "CS-101",
            category = "Technology",
            summary = "Develop practical digital literacy across office productivity, typing, and internet skills.",
            description = "Hands-on computer training equipping students for modern academic and workplace environments. Learners build typing fluency, document formatting, spreadsheet logic, and safe internet habits.",
            topics = listOf(
                "Computer Fundamentals",
                "Keyboard and Typing",
                "MS Word",
                "MS Excel",
                "PowerPoint",
                "Internet Skills",
                "Digital Literacy"
            ),
            level = "Beginner to Practical",
            durationLabel = "10 Weeks"
        )
    )
}

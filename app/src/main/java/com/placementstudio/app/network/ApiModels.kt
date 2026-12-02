package com.placementstudio.app.network

// ── Auth ──────────────────────────────────────────────────────
data class LoginRequest(val email: String, val password: String)
data class RegisterRequest(val name: String, val email: String, val password: String)

data class UserProfileDto(
    val target_role: String? = null,
    val college: String? = null,
    val cgpa: Double? = null,
    val skills: List<String>? = emptyList()
)

data class UserDto(
    val id: Int,
    val name: String,
    val email: String,
    val role: String,
    val profile: UserProfileDto = UserProfileDto()
)

data class AuthResponse(val user: UserDto, val csrf: String)

// ── Profile & Dashboard ───────────────────────────────────────
data class ProfileUpdateRequest(
    val target_role: String,
    val college: String,
    val cgpa: Double?,
    val skills: List<String>
)

data class DashboardCountsDto(
    val interviews: Int = 0,
    val quizzes: Int = 0,
    val resumes: Int = 0
)

data class RoleRecommendationDto(
    val role: String,
    val coverage: Int,
    val missing: List<String> = emptyList()
)

data class ActivityItemDto(
    val id: Int,
    val kind: String,
    val created: String,
    val title: String
)

data class NextStepDto(
    val skill: String,
    val action: String
)

data class DashboardDto(
    val counts: DashboardCountsDto = DashboardCountsDto(),
    val quiz_average: Int? = null,
    val recommendations: List<RoleRecommendationDto> = emptyList(),
    val activity: List<ActivityItemDto> = emptyList(),
    val next_steps: List<NextStepDto> = emptyList()
)

// ── Resumes ───────────────────────────────────────────────────
data class ResumeParseResponse(val text: String)

data class ResumeAnalyzeRequest(
    val resume: String,
    val job: String,
    val title: String = "Resume review"
)

data class ResumeRecordDto(
    val id: Int,
    val title: String? = null,
    val score: Int? = null,
    val matched: List<String> = emptyList(),
    val missing: List<String> = emptyList(),
    val skills: List<String> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val created: String? = null
)

// ── Mock Interviews ───────────────────────────────────────────
data class InterviewStatusDto(
    val online: Boolean = false,
    val ready: Boolean = false,
    val model: String = "",
    val provider: String? = null
)

data class StartInterviewRequest(
    val role: String = "Backend developer",
    val kind: String = "Technical",
    val resume_id: Int? = null,
    val rounds: Int = 3,
    val language: String = "English"
)

data class AnswerRequest(val answer: String, val turn: Int)

data class ChatMessageDto(val role: String, val content: String)

data class EvaluationDto(
    val correctness: Int,
    val clarity: Int,
    val depth: Int,
    val feedback: String,
    val next_question: String
)

data class InterviewSessionDto(
    val id: Int,
    val role: String,
    val interview_type: String = "Technical",
    val rounds: Int = 3,
    val language: String = "English",
    val status: String = "active",
    val messages: List<ChatMessageDto> = emptyList(),
    val evaluations: List<EvaluationDto> = emptyList(),
    val created: String? = null
)

// ── Quizzes ───────────────────────────────────────────────────
data class QuizStartRequest(val topic: String)

data class QuizQuestionDto(
    val id: String,
    val question: String,
    val options: List<String>
)

data class QuizSessionDto(
    val id: Int,
    val topic: String,
    val questions: List<QuizQuestionDto> = emptyList()
)

data class QuizSubmitRequest(val answers: Map<String, Int>)

data class QuizResultItemDto(
    val id: String,
    val question: String,
    val options: List<String>,
    val selected: Int,
    val correct: Int,
    val explanation: String
)

data class QuizResultDto(
    val id: Int,
    val topic: String,
    val score: Int,
    val results: List<QuizResultItemDto> = emptyList()
)

// ── Coding Practice ───────────────────────────────────────────
data class CodingExampleDto(val input: String, val output: String)

data class CodingProblemDto(
    val id: String,
    val title: String,
    val difficulty: String,
    val topic: String = "",
    val description: String,
    val signature: String,
    val examples: List<CodingExampleDto> = emptyList()
)

// ── AI Coach & Models ─────────────────────────────────────────
data class CoachRequest(
    val task: String,
    val prompt: String,
    val language: String = "English"
)

data class CoachResponse(val answer: String, val model: String, val task: String)

data class ModelInfoDto(
    val id: String,
    val name: String,
    val type: String,
    val status: String
)

data class ModelsListDto(val count: Int, val models: List<ModelInfoDto>)

package com.example.ai

data class IdeaRequest(
    val niche: String,
    val platform: String,
    val topic: String,
    val targetAudience: String,
    val language: String,
    val contentFormat: String,
    val objective: String,
    val tone: String
)

data class GeneratedIdeaPayload(
    val title: String,
    val summary: String,
    val targetAudience: String,
    val hook: String,
    val contentFormat: String,
    val valueProposition: String,
    val thumbnailConcept: String,
    val suggestedDuration: String,
    val suggestedCta: String,
    val contentStructure: List<String>
)

data class ScriptRequest(
    val topic: String,
    val platform: String,
    val language: String,
    val duration: String,
    val targetAudience: String,
    val tone: String,
    val format: String,
    val storytellingStyle: String,
    val objective: String,
    val ideaContext: String = ""
)

enum class AiEditAction(
    val label: String,
    val replacesFullScript: Boolean,
    val instruction: String
) {
    IMPROVE_WRITING(
        label = "Improve writing",
        replacesFullScript = true,
        instruction = "Polish grammar, pacing, clarity, and natural spoken cadence while preserving the structure and meaning."
    ),
    MAKE_ENGAGING(
        label = "More engaging",
        replacesFullScript = true,
        instruction = "Increase audience retention with tighter phrasing, vivid analogies, open loops, and stronger rhythm."
    ),
    SIMPLIFY(
        label = "Simplify",
        replacesFullScript = true,
        instruction = "Simplify complex sentences and jargon into clear, accessible everyday spoken language."
    ),
    EXPAND(
        label = "Expand",
        replacesFullScript = true,
        instruction = "Deepen explanations with concrete supporting examples, practical nuances, and clearer transitions."
    ),
    SHORTEN(
        label = "Shorten",
        replacesFullScript = true,
        instruction = "Tighten the script by roughly 30% to remove filler while keeping the core hook, value, and CTA."
    ),
    IMPROVE_HOOK(
        label = "Improve hook",
        replacesFullScript = true,
        instruction = "Rewrite the opening hook section to grab attention immediately in the first 3-5 seconds while keeping the rest of the script intact."
    ),
    ADD_STORYTELLING(
        label = "Add storytelling",
        replacesFullScript = true,
        instruction = "Weave authentic narrative tension, relatable creator moments, and retention-focused story beats into the script."
    ),
    IMPROVE_TRANSITIONS(
        label = "Improve transitions",
        replacesFullScript = true,
        instruction = "Strengthen transitions between every section so viewers glide naturally from hook to CTA."
    ),
    REWRITE_CONCLUSION(
        label = "Rewrite conclusion",
        replacesFullScript = true,
        instruction = "Rewrite the conclusion section so it lands with memorable clarity and flows effortlessly into the call to action."
    ),
    ALTERNATIVE_TITLES(
        label = "Alternative titles",
        replacesFullScript = false,
        instruction = "Generate 6 compelling, non-clickbait title options tailored for this script's platform and audience."
    ),
    GENERATE_CTA(
        label = "Generate CTA",
        replacesFullScript = false,
        instruction = "Generate 4 distinct, natural-sounding call-to-action endings (engagement, subscribe/follow, save/share, and next-video bridge)."
    )
}

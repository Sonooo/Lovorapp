package com.example.data.games

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TodHistoryItem(
    val type: String, // "TRUTH" or "DARE"
    val heatLevel: String,
    val prompt: String,
    val completedBy: String,
    val status: String = "DONE" // "DONE" or "SKIPPED"
)

@JsonClass(generateAdapter = true)
data class CustomTodPrompt(
    val type: String,
    val heatLevel: String,
    val prompt: String
)

@JsonClass(generateAdapter = true)
data class TruthOrDareState(
    val heatLevel: String = "FLIRTY", // "SWEET", "FLIRTY", "SPICY"
    val activeType: String = "", // "", "TRUTH", "DARE"
    val currentPrompt: String = "",
    val turnName: String = "",
    val completedCount: Int = 0,
    val history: List<TodHistoryItem> = emptyList(),
    val customPrompts: List<CustomTodPrompt> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RoleplayMessage(
    val senderName: String,
    val roleLabel: String,
    val text: String,
    val timestamp: Long = 0L
)

@JsonClass(generateAdapter = true)
data class RoleplayState(
    val category: String = "ALL", // "ALL", "ROMANTIC", "PLAYFUL", "SPICY"
    val scenarioId: String = "rp_1",
    val title: String = "Midnight Rooftop Bar",
    val vibe: String = "FLIRTY",
    val setting: String = "Two strangers lock eyes under warm string lights while a slow song plays over the city.",
    val roleA: String = "Mystery Stranger",
    val roleB: String = "Charismatic Bartender",
    val opener: String = "You look like someone who orders something strong and knows how to keep a secret.",
    val activeTwist: String = "",
    val swappedRoles: Boolean = false,
    val messages: List<RoleplayMessage> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DesireDiceState(
    val heatLevel: String = "FLIRTY", // "SWEET", "FLIRTY", "SPICY"
    val action: String = "Whisper",
    val target: String = "Ear",
    val duration: String = "15 seconds",
    val rolledBy: String = "",
    val rollCount: Int = 0,
    val history: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RouletteState(
    val heatLevel: String = "FLIRTY", // "SWEET", "FLIRTY", "SPICY"
    val selectedIndex: Int = -1,
    val rotationDegrees: Float = 0f,
    val lastResult: String = "",
    val spunBy: String = "",
    val completed: Boolean = false,
    val spinCount: Int = 0
)

data class RoleplayScenario(
    val id: String,
    val title: String,
    val category: String, // "ROMANTIC", "PLAYFUL", "SPICY"
    val vibe: String,
    val setting: String,
    val roleA: String,
    val roleB: String,
    val opener: String,
    val twists: List<String>
)

object CoupleGameDecks {

    val drawPackPrompts: Map<String, List<Pair<String, String>>> = mapOf(
        "COZY" to GameLogic.drawPrompts,
        "DATE" to listOf(
            "Red Wine" to "Candlelit dinner pour",
            "Slow Dance" to "Spinning in the kitchen",
            "Rose Bouquet" to "Classic romantic surprise",
            "Polaroid" to "Instant memory snapshot",
            "Rooftop View" to "City lights at midnight",
            "Movie Ticket" to "Front row date night",
            "Gelato Cup" to "Two spoons sharing",
            "Hotel Key" to "Weekend escape door",
            "Letter Seal" to "Wax-stamped love note",
            "Vinyl Record" to "Soft crackling playlist",
            "Balcony Lights" to "Warm evening glow",
            "Chocolate Box" to "Sweetest gift"
        ),
        "SPICY" to listOf(
            "Lipstick Mark" to "Left behind after a kiss",
            "Bubble Bath" to "Warm foam and candles",
            "Silk Scarf" to "Playful blindfold prop",
            "Massage Oil" to "Relaxing late-night treat",
            "Love Note" to "Tucked inside a pocket",
            "Midnight Kiss" to "When the clock strikes 12",
            "Secret Wink" to "Across a crowded room",
            "Bow Tie" to "Dressed to impress",
            "Strawberries" to "Dipped in dark chocolate",
            "Scented Candle" to "Sets the mood",
            "Do Not Disturb" to "Hung on the door handle",
            "Feather" to "Light teasing touch"
        )
    )

    val truths: Map<String, List<String>> = mapOf(
        "SWEET" to listOf(
            "What small thing I did recently made you fall for me all over again?",
            "When did you first realize you wanted me to be more than a friend?",
            "Which memory of us always makes you smile on a tough day?",
            "What is your favorite way to be comforted when you feel tired?",
            "What tiny habit of mine would you genuinely miss the most?",
            "What song instantly reminds you of one of our best moments?",
            "If we could re-live one day together right now, which day is it?",
            "What compliment from me has stayed in your head the longest?",
            "What future trip or home moment excites you most with me?",
            "When do you feel the safest and most seen by me?"
        ),
        "FLIRTY" to listOf(
            "What outfit of mine makes it hardest for you to focus?",
            "When was the last time you wanted to kiss me in the middle of a crowd?",
            "What's a secret crush-like thought you had about me this week?",
            "Which part of my smile, voice, or touch drives you crazy first?",
            "If you had to rate our very first kiss from 1–10, what gets the bonus point?",
            "What's one flirty text you almost sent me today but held back?",
            "Where is your favorite unexpected place for me to kiss you?",
            "What's the hottest moment you remember from our dates so far?",
            "Which compliment do you wish I whispered in your ear more often?",
            "If I gave you 30 seconds of no-rules attention right now, how would you start?"
        ),
        "SPICY" to listOf(
            "What is one romantic fantasy or date-night scenario you've been shy to suggest?",
            "Do you prefer slow teasing build-up or bold, can't-wait energy?",
            "What is something I do without realizing that instantly turns you on?",
            "Which of our kisses or late nights still lives rent-free in your mind?",
            "Where on your body is your favorite surprise spot to be kissed or traced?",
            "What's the boldest thing you've ever wanted to whisper to me in public?",
            "If we locked our phones away for a whole night with no interruptions, what's the plan?",
            "What scent, song, or lighting instantly puts you in the mood?",
            "What's a playful dare you've always secretly hoped I would pick for you?",
            "Describe our ideal after-midnight moment in just three words."
        )
    )

    val dares: Map<String, List<String>> = mapOf(
        "SWEET" to listOf(
            "Give me a genuine 15-second hug or send a sweet voice note explaining why you appreciate me.",
            "Share three specific things you adore about me without pausing.",
            "Write a two-line love note in our Inbox right now.",
            "Plan our next mini-date in under 30 seconds — day, vibe, and treat.",
            "Hold my gaze for 20 seconds without laughing (or send your softest selfie).",
            "Do your best impression of how I greet you when I'm excited.",
            "Name a song and promise to slow dance to it with me next time we meet.",
            "Give me a gentle hand or forehead kiss (or draw a heart doodle right now).",
            "Share the exact moment you knew I was your person.",
            "Save one cozy date idea to our Bucket List right now."
        ),
        "FLIRTY" to listOf(
            "Whisper the cheekiest compliment you can think of in my ear (or send it as a voice note).",
            "Send your best flirty selfie right now — no retakes allowed.",
            "Give me a slow 20-second kiss right on the cheek, hand, or lips — your pick.",
            "Describe in one sentence what you'd do if we were alone on a rainy rooftop right now.",
            "Let me pick your nickname for the rest of tonight.",
            "Trace my hand or shoulder slowly for 15 seconds without breaking eye contact.",
            "Type the boldest pickup line you can invent using my name.",
            "Pick one song to play while we slow dance close together for one full verse.",
            "Compliment three things about my look tonight like you're trying to win my number.",
            "Give me a playful 10-second wink and stare contest — loser owes a kiss."
        ),
        "SPICY" to listOf(
            "Give me a slow 30-second neck or shoulder massage — take your time.",
            "Lean in close and whisper the exact words you want to hear from me tonight.",
            "Switch to our Roleplay game and play out one full scene in character.",
            "Kiss three different spots slowly while I keep my eyes closed.",
            "Send a teasing countdown message telling me what I owe you next time we're alone.",
            "Let me blindfold you (or close your eyes) for 20 seconds while I choose one gentle touch.",
            "Give me a slow, breathless kiss — no rushing, pause once right in the middle.",
            "Play DJ: pick the moodiest late-night song you know and hold me close for the intro.",
            "Describe our hottest night-in fantasy in two teasing sentences.",
            "Your turn ends with a secret dare you invent for me — keep it unforgettable."
        )
    )

    val roleplayScenarios: List<RoleplayScenario> = listOf(
        RoleplayScenario(
            id = "rp_1",
            title = "Midnight Rooftop Bar",
            category = "SPICY",
            vibe = "FLIRTY",
            setting = "Two strangers lock eyes under warm string lights while a slow song plays over the city.",
            roleA = "Mystery Stranger",
            roleB = "Charismatic Bartender",
            opener = "You look like someone who orders something strong and knows how to keep a secret.",
            twists = listOf(
                "Twist: Closing time hits early — only two seats remain on the terrace.",
                "Twist: Suddenly it starts pouring rain and you share one umbrella.",
                "Twist: You slip a napkin with a room number or dare across the bar."
            )
        ),
        RoleplayScenario(
            id = "rp_2",
            title = "Rainy Bookshop Hideaway",
            category = "ROMANTIC",
            vibe = "COZY",
            setting = "A summer storm traps both of you in a tiny candlelit bookshop after hours.",
            roleA = "Lost Traveler",
            roleB = "Bookshop Keeper",
            opener = "Looks like the rain decided you're staying here a little longer… want some tea?",
            twists = listOf(
                "Twist: The lights flicker out and only one lantern remains.",
                "Twist: You both reach for the exact same love poem book at once.",
                "Twist: You find a handwritten note tucked inside page 42."
            )
        ),
        RoleplayScenario(
            id = "rp_3",
            title = "First-Class Night Flight",
            category = "SPICY",
            vibe = "SPICY",
            setting = "Overnight flight, dimmed cabin lights, two seatmates who accidentally hit it off instantly.",
            roleA = "Bold Jet-Setter",
            roleB = "Shy Architect",
            opener = "Normally I sleep the whole flight, but I have a feeling you're better company than a movie.",
            twists = listOf(
                "Twist: Turbulence hits and one of you grabs the other's hand.",
                "Twist: You share one blanket and one pair of headphones.",
                "Twist: The crew brings champagne for a surprise anniversary toast."
            )
        ),
        RoleplayScenario(
            id = "rp_4",
            title = "Secret Art Gallery Heist",
            category = "PLAYFUL",
            vibe = "PLAYFUL",
            setting = "Two charming rivals bump into each other admiring the same painting after closing.",
            roleA = "Smooth Thief",
            roleB = "Undercover Detective",
            opener = "Funny meeting you here… should I hand over the key or ask you to dance first?",
            twists = listOf(
                "Twist: Security footsteps echo — you have to hide close together.",
                "Twist: You realize you're both actually after the same secret letter.",
                "Twist: Winner gets to demand any dare after escaping."
            )
        ),
        RoleplayScenario(
            id = "rp_5",
            title = "Hotel Penthouse Check-In",
            category = "SPICY",
            vibe = "SPICY",
            setting = "You pretend you've never met before while checking into a luxury weekend suite.",
            roleA = "VIP Guest",
            roleB = "Private Concierge",
            opener = "Welcome to the top floor. Tell me your mood tonight and I'll arrange everything.",
            twists = listOf(
                "Twist: The balcony hot tub is already heated under the stars.",
                "Twist: Room service arrives with strawberries and chilled sparkling cider.",
                "Twist: No phones allowed past this doorway for the next hour."
            )
        ),
        RoleplayScenario(
            id = "rp_6",
            title = "Late-Night Chef's Kitchen",
            category = "ROMANTIC",
            vibe = "FLIRTY",
            setting = "One of you is cooking a secret midnight dish when the other sneaks in for a taste.",
            roleA = "Midnight Chef",
            roleB = "Hungry Intruder",
            opener = "Hands off the spoon — if you want a bite, you have to earn it.",
            twists = listOf(
                "Twist: A smudge of flour or sauce lands right on someone's cheek.",
                "Twist: A slow jazz song comes on while the sauce simmers.",
                "Twist: You feed each other blindfolded and guess the spice."
            )
        ),
        RoleplayScenario(
            id = "rp_7",
            title = "Masquerade Ball Encounter",
            category = "SPICY",
            vibe = "SPICY",
            setting = "Candlelit ballroom, velvet masks, and a mysterious waltz where names aren't allowed.",
            roleA = "Masked Duchess/Duke",
            roleB = "Enigmatic Dancer",
            opener = "I don't need to see your face to know you're trouble. One dance?",
            twists = listOf(
                "Twist: Midnight chimes — you have to confess one secret before unmasking.",
                "Twist: Slip out onto the moonlit garden balcony together.",
                "Twist: Trade one lingering whisper before the music ends."
            )
        ),
        RoleplayScenario(
            id = "rp_8",
            title = "Stargazing Cabin Snowed In",
            category = "ROMANTIC",
            vibe = "COZY",
            setting = "A surprise snowfall locks the cabin driveway with a crackling fire and wool blankets.",
            roleA = "Fireside Dreamer",
            roleB = "Mountain Host",
            opener = "Looks like the roads are closed until morning. Any complaints?",
            twists = listOf(
                "Twist: Play three rounds of Truth or Dare before leaving the fireplace.",
                "Twist: Hot cocoa turns into a slow kiss contest.",
                "Twist: Write one wish for each other to open next winter."
            )
        ),
        RoleplayScenario(
            id = "rp_9",
            title = "Celebrity & Bodyguard",
            category = "PLAYFUL",
            vibe = "FLIRTY",
            setting = "Sneaking out the back exit after a premiere to steal one normal hour together.",
            roleA = "Famous Star",
            roleB = "Loyal Bodyguard",
            opener = "You're supposed to keep everyone away from me… does that rule apply to you too?",
            twists = listOf(
                "Twist: Paparazzi flash outside — step into the shadows together.",
                "Twist: You commandeer a rooftop lookout with skyline views.",
                "Twist: Five minutes off-duty with zero rules."
            )
        ),
        RoleplayScenario(
            id = "rp_10",
            title = "Speed Dating Re-Do",
            category = "PLAYFUL",
            vibe = "PLAYFUL",
            setting = "Re-enact meeting for the very first time with a 2-minute timer and bold flirting.",
            roleA = "Table Seven",
            roleB = "Hopeful Romantic",
            opener = "We have two minutes to convince each other to skip the rest of these tables.",
            twists = listOf(
                "Twist: Ask the boldest question you were scared to ask on day one.",
                "Twist: Bell rings — decide whether to sneak out together right now.",
                "Twist: Share your most honest first impression."
            )
        )
    )

    val diceActions: Map<String, List<String>> = mapOf(
        "SWEET" to listOf("Hold", "Kiss", "Compliment", "Cuddle", "Smile at", "Trace", "Brush", "Warm"),
        "FLIRTY" to listOf("Kiss", "Whisper to", "Trace", "Nibble gently", "Tease", "Slow kiss", "Compliment", "Brush lips on"),
        "SPICY" to listOf("Deep kiss", "Trace slowly", "Whisper to", "Massage", "Gentle bite", "Warm breath on", "Tease", "Trail kisses on")
    )

    val diceTargets: Map<String, List<String>> = mapOf(
        "SWEET" to listOf("Hand", "Forehead", "Cheek", "Shoulder", "Nose", "Fingers", "Hair", "Heart"),
        "FLIRTY" to listOf("Lips", "Ear", "Neck", "Collarbone", "Wrist", "Cheek", "Back", "Palm"),
        "SPICY" to listOf("Neck", "Ear", "Lips", "Collarbone", "Lower back", "Waist", "Inner wrist", "Shoulder")
    )

    val diceDurations: Map<String, List<String>> = mapOf(
        "SWEET" to listOf("10 seconds", "20 seconds", "With eyes closed", "3 times", "While smiling", "In silence"),
        "FLIRTY" to listOf("15 seconds", "30 seconds", "Slow motion", "Eyes closed", "Until they laugh", "Twice"),
        "SPICY" to listOf("20 seconds", "45 seconds", "Teasingly slow", "Blindfolded", "No hands", "Until they gasp")
    )

    val rouletteSegments: Map<String, List<String>> = mapOf(
        "SWEET" to listOf(
            "3 Sweet Compliments",
            "1-Min Cuddle",
            "Forehead Kiss",
            "Plan Next Date",
            "Favorite Memory",
            "Slow Song Dance",
            "Hand Massage",
            "Love Note Gift"
        ),
        "FLIRTY" to listOf(
            "Flirty Voice Note",
            "20s Eye Stare",
            "Whisper a Secret",
            "Cheek or Lip Kiss",
            "Pick a Nickname",
            "Bold Selfie Swap",
            "Trace My Hand",
            "Surprise Compliment"
        ),
        "SPICY" to listOf(
            "30s Neck Massage",
            "Slow Kiss Pause",
            "Secret Fantasy",
            "Blindfold Touch",
            "Play a Roleplay",
            "Teasing Dare",
            "3 Things I Crave",
            "Midnight Promise"
        )
    )
}

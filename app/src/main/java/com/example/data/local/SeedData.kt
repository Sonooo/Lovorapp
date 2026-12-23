package com.example.data.local

object SeedData {

    val decks: List<QuestionDeckEntity> = listOf(
        QuestionDeckEntity(
            id = "never_have_i_ever",
            title = "Never Have I Ever",
            subtitle = "Playful confessions and sweet surprises",
            tag = "Playful",
            isPremium = false,
            orderIndex = 0
        ),
        QuestionDeckEntity(
            id = "green_or_red_flag",
            title = "Green Flag or Red Flag?",
            subtitle = "Test your relationship radar together",
            tag = "Fun",
            isPremium = false,
            orderIndex = 1
        ),
        QuestionDeckEntity(
            id = "agree_or_disagree",
            title = "Agree or Disagree?",
            subtitle = "Hot takes and cozy debates for two",
            tag = "Debate",
            isPremium = false,
            orderIndex = 2
        ),
        QuestionDeckEntity(
            id = "spill_the_tea",
            title = "Spill The Tea",
            subtitle = "Juicy memories and honest little truths",
            tag = "Honest",
            isPremium = false,
            orderIndex = 3
        ),
        QuestionDeckEntity(
            id = "would_you_rather",
            title = "Would You Rather?",
            subtitle = "Two cozy options, one tough pick",
            tag = "Plus",
            isPremium = true,
            orderIndex = 4
        ),
        QuestionDeckEntity(
            id = "deep_questions",
            title = "Deep Questions",
            subtitle = "Slow, meaningful late-night talks",
            tag = "Plus",
            isPremium = true,
            orderIndex = 5
        )
    )

    val questions: List<QuestionEntity> = listOf(
        // 1. Never Have I Ever (10)
        QuestionEntity("nhie_1", "never_have_i_ever", "Never have I ever smiled at my phone in public reading a text from you.", "THIS_OR_THAT", "Guilty!", "Never!", 0),
        QuestionEntity("nhie_2", "never_have_i_ever", "Never have I ever replayed our favorite memory in my head just to fall asleep.", "THIS_OR_THAT", "Guilty!", "Never!", 1),
        QuestionEntity("nhie_3", "never_have_i_ever", "Never have I ever secretly practiced what I was going to say before calling you.", "THIS_OR_THAT", "Guilty!", "Never!", 2),
        QuestionEntity("nhie_4", "never_have_i_ever", "Never have I ever stolen a bite of your food after saying I wasn't hungry.", "THIS_OR_THAT", "Guilty!", "Never!", 3),
        QuestionEntity("nhie_5", "never_have_i_ever", "Never have I ever pretended to like a movie just because you loved it.", "THIS_OR_THAT", "Guilty!", "Never!", 4),
        QuestionEntity("nhie_6", "never_have_i_ever", "Never have I ever saved a silly screenshot of you just to cheer myself up later.", "THIS_OR_THAT", "Guilty!", "Never!", 5),
        QuestionEntity("nhie_7", "never_have_i_ever", "Never have I ever planned a surprise date in my head months before telling you.", "THIS_OR_THAT", "Guilty!", "Never!", 6),
        QuestionEntity("nhie_8", "never_have_i_ever", "Never have I ever fallen asleep mid-conversation while texting you.", "THIS_OR_THAT", "Guilty!", "Never!", 7),
        QuestionEntity("nhie_9", "never_have_i_ever", "Never have I ever bragged about you to a stranger.", "THIS_OR_THAT", "Guilty!", "Never!", 8),
        QuestionEntity("nhie_10", "never_have_i_ever", "Never have I ever bought snacks specifically thinking about your cravings.", "THIS_OR_THAT", "Guilty!", "Never!", 9),

        // 2. Green Flag or Red Flag? (10)
        QuestionEntity("grf_1", "green_or_red_flag", "Leaving random voice notes just to share a tiny win from the day.", "THIS_OR_THAT", "Green Flag", "Red Flag", 0),
        QuestionEntity("grf_2", "green_or_red_flag", "Sending 'text me when you get home' every single night.", "THIS_OR_THAT", "Green Flag", "Red Flag", 1),
        QuestionEntity("grf_3", "green_or_red_flag", "Ordering dessert for the table before even looking at mains.", "THIS_OR_THAT", "Green Flag", "Red Flag", 2),
        QuestionEntity("grf_4", "green_or_red_flag", "Remembering how your partner takes their coffee on day one.", "THIS_OR_THAT", "Green Flag", "Red Flag", 3),
        QuestionEntity("grf_5", "green_or_red_flag", "Refusing to start the next episode of a show without each other.", "THIS_OR_THAT", "Green Flag", "Red Flag", 4),
        QuestionEntity("grf_6", "green_or_red_flag", "Leaving twenty browser tabs open for future trip ideas together.", "THIS_OR_THAT", "Green Flag", "Red Flag", 5),
        QuestionEntity("grf_7", "green_or_red_flag", "Sharing your phone passcode without even being asked.", "THIS_OR_THAT", "Green Flag", "Red Flag", 6),
        QuestionEntity("grf_8", "green_or_red_flag", "Starting a playful debate over whether pineapple belongs on pizza.", "THIS_OR_THAT", "Green Flag", "Red Flag", 7),
        QuestionEntity("grf_9", "green_or_red_flag", "Sending memes at 2 AM with zero context.", "THIS_OR_THAT", "Green Flag", "Red Flag", 8),
        QuestionEntity("grf_10", "green_or_red_flag", "Keeping movie tickets and café receipts inside a journal.", "THIS_OR_THAT", "Green Flag", "Red Flag", 9),

        // 3. Agree or Disagree? (10)
        QuestionEntity("aod_1", "agree_or_disagree", "Breakfast for dinner beats a fancy restaurant any night.", "THIS_OR_THAT", "Agree", "Disagree", 0),
        QuestionEntity("aod_2", "agree_or_disagree", "A spontaneous road trip is better than a meticulously planned vacation.", "THIS_OR_THAT", "Agree", "Disagree", 1),
        QuestionEntity("aod_3", "agree_or_disagree", "Quiet mornings together are more romantic than big date nights.", "THIS_OR_THAT", "Agree", "Disagree", 2),
        QuestionEntity("aod_4", "agree_or_disagree", "Who is more likely to lose track of time in a bookstore?", "GUESS_WHO", "Me", "Partner", 3),
        QuestionEntity("aod_5", "agree_or_disagree", "Handwritten letters mean more than expensive gifts.", "THIS_OR_THAT", "Agree", "Disagree", 4),
        QuestionEntity("aod_6", "agree_or_disagree", "Rainy weather automatically makes cozy indoor dates ten times better.", "THIS_OR_THAT", "Agree", "Disagree", 5),
        QuestionEntity("aod_7", "agree_or_disagree", "Sharing headphones on a walk feels like a movie scene.", "THIS_OR_THAT", "Agree", "Disagree", 6),
        QuestionEntity("aod_8", "agree_or_disagree", "Homemade pizza night is unbeatable for a Friday evening.", "THIS_OR_THAT", "Agree", "Disagree", 7),
        QuestionEntity("aod_9", "agree_or_disagree", "Taking blurry candid photos captures memories better than posed ones.", "THIS_OR_THAT", "Agree", "Disagree", 8),
        QuestionEntity("aod_10", "agree_or_disagree", "Every couple needs a secret inside joke nobody else understands.", "THIS_OR_THAT", "Agree", "Disagree", 9),

        // 4. Spill The Tea (10)
        QuestionEntity("stt_1", "spill_the_tea", "What was your honest very first impression of me?", "OPEN", "", "", 0),
        QuestionEntity("stt_2", "spill_the_tea", "Who takes longer to get ready when we're running late?", "GUESS_WHO", "Me", "Partner", 1),
        QuestionEntity("stt_3", "spill_the_tea", "What tiny habit of mine secretly makes you laugh every time?", "OPEN", "", "", 2),
        QuestionEntity("stt_4", "spill_the_tea", "Who is more likely to cry during an animated movie?", "GUESS_WHO", "Me", "Partner", 3),
        QuestionEntity("stt_5", "spill_the_tea", "What's one song that instantly reminds you of us?", "OPEN", "", "", 4),
        QuestionEntity("stt_6", "spill_the_tea", "If we could teleport to any café right now, where would we go?", "OPEN", "", "", 5),
        QuestionEntity("stt_7", "spill_the_tea", "Who says 'let's sleep early' and then stays up scrolling the longest?", "GUESS_WHO", "Me", "Partner", 6),
        QuestionEntity("stt_8", "spill_the_tea", "What's a compliment I gave you that you still think about?", "OPEN", "", "", 7),
        QuestionEntity("stt_9", "spill_the_tea", "Which meal that we've shared lives rent-free in your memory?", "OPEN", "", "", 8),
        QuestionEntity("stt_10", "spill_the_tea", "What's the most adorable thing I do without realizing it?", "OPEN", "", "", 9),

        // 5. Would You Rather? (10 - Premium)
        QuestionEntity("wyr_1", "would_you_rather", "Spend a whole weekend in a cozy mountain cabin or a sunlit coastal town?", "THIS_OR_THAT", "Mountain Cabin", "Coastal Town", 0),
        QuestionEntity("wyr_2", "would_you_rather", "Cook a three-course meal together or picnic under the stars?", "THIS_OR_THAT", "Cook Together", "Starry Picnic", 1),
        QuestionEntity("wyr_3", "would_you_rather", "Slow dance in the kitchen or catch the sunrise from a rooftop?", "THIS_OR_THAT", "Kitchen Dance", "Sunrise Rooftop", 2),
        QuestionEntity("wyr_4", "would_you_rather", "Have unlimited flights together or a dream home with a garden?", "THIS_OR_THAT", "Unlimited Flights", "Dream Home", 3),
        QuestionEntity("wyr_5", "would_you_rather", "Re-live our first date or fast-forward ten years for one afternoon?", "THIS_OR_THAT", "First Date", "10 Years Ahead", 4),
        QuestionEntity("wyr_6", "would_you_rather", "Only watch comedies together or only watch mystery thrillers?", "THIS_OR_THAT", "Comedies", "Thrillers", 5),
        QuestionEntity("wyr_7", "would_you_rather", "Have a week with zero phones together or a spontaneous overnight train trip?", "THIS_OR_THAT", "Zero Phones", "Night Train", 6),
        QuestionEntity("wyr_8", "would_you_rather", "Always share desserts or always get two separate favorites?", "THIS_OR_THAT", "Share Dessert", "Two Favorites", 7),
        QuestionEntity("wyr_9", "would_you_rather", "Host Sunday brunch for friends or keep Sundays just for the two of us?", "THIS_OR_THAT", "Sunday Brunch", "Just Us Two", 8),
        QuestionEntity("wyr_10", "would_you_rather", "Learn pottery together or take a weekend baking class?", "THIS_OR_THAT", "Pottery Class", "Baking Class", 9),

        // 6. Deep Questions (10 - Premium)
        QuestionEntity("dq_1", "deep_questions", "When do you feel most deeply understood and safe with me?", "OPEN", "", "", 0),
        QuestionEntity("dq_2", "deep_questions", "What small ritual would you love us to start this season?", "OPEN", "", "", 1),
        QuestionEntity("dq_3", "deep_questions", "How have we changed each other for the better since day one?", "OPEN", "", "", 2),
        QuestionEntity("dq_4", "deep_questions", "What dream for our future excites you the most right now?", "OPEN", "", "", 3),
        QuestionEntity("dq_5", "deep_questions", "When life feels overwhelming, how can I best show up for you?", "OPEN", "", "", 4),
        QuestionEntity("dq_6", "deep_questions", "What's one chapter of your past that shaped how you love today?", "OPEN", "", "", 5),
        QuestionEntity("dq_7", "deep_questions", "Which version of a quiet Sunday feels like pure happiness to you?", "OPEN", "", "", 6),
        QuestionEntity("dq_8", "deep_questions", "What fear feels lighter simply because we're on the same team?", "OPEN", "", "", 7),
        QuestionEntity("dq_9", "deep_questions", "If we wrote a letter to ourselves five years from now, what would it say?", "OPEN", "", "", 8),
        QuestionEntity("dq_10", "deep_questions", "What is something you're proud of us for navigating together?", "OPEN", "", "", 9)
    )

    val dateIdeas: List<DateIdeaEntity> = listOf(
        // Outdoor (4)
        DateIdeaEntity("di_1", "Golden Hour Botanical Walk", "Bring iced drinks and stroll slowly through the quietest garden paths before sunset.", "Outdoor", "LOW", false),
        DateIdeaEntity("di_2", "Lakeside Blanket Picnic", "Pack fresh fruit, sourdough, and a card game for an unhurried afternoon by the water.", "Outdoor", "LOW", false),
        DateIdeaEntity("di_3", "Sunrise Lookout Coffee", "Wake up early with thermoses of warm coffee and watch the city turn gold.", "Outdoor", "MEDIUM", false),
        DateIdeaEntity("di_4", "Neighborhood Bike Loop", "Pick two cafés on the map and cruise between them exploring side streets.", "Outdoor", "HIGH", false),

        // Cozy Night In (4)
        DateIdeaEntity("di_5", "Living Room Blanket Fort", "String fairy lights, stack every pillow, and queue up a comfort movie double feature.", "Cozy Night In", "LOW", false),
        DateIdeaEntity("di_6", "Candlelit Vinyl & Board Games", "Light a cedar candle, play full albums start-to-finish, and duel at two-player games.", "Cozy Night In", "LOW", false),
        DateIdeaEntity("di_7", "At-Home Spa & Face Masks", "Put on soft robes, warm towels, relaxing playlists, and unwind completely.", "Cozy Night In", "LOW", false),
        DateIdeaEntity("di_8", "Midnight Stargazing Balcony", "Wrap up in thick blankets, name constellations, and trade wish-list dreams.", "Cozy Night In", "LOW", false),

        // Foodie (4)
        DateIdeaEntity("di_9", "Blindfold Taste Test", "Each pick three fun snacks or sparkling drinks and guess the flavors blindfolded.", "Foodie", "LOW", false),
        DateIdeaEntity("di_10", "Handmade Pasta & Tiramisu", "Roll fresh dough together with flour everywhere and finish with espresso dessert.", "Foodie", "MEDIUM", false),
        DateIdeaEntity("di_11", "Taco & Gelato Crawl", "Walk to one spot for street tacos and another for the best scoop nearby.", "Foodie", "MEDIUM", false),
        DateIdeaEntity("di_12", "Farmers Market Brunch", "Pick one mystery ingredient each at the market and invent a brunch plate.", "Foodie", "MEDIUM", false),

        // Creative (4)
        DateIdeaEntity("di_13", "Swap Canvas Portrait Night", "Paint each other in 20 minutes with a timer, then reveal at the exact same moment.", "Creative", "LOW", true),
        DateIdeaEntity("di_14", "Clay Trinket Dish Making", "Grab air-dry clay and sculpt ring dishes, tiny mugs, or desk buddies together.", "Creative", "MEDIUM", false),
        DateIdeaEntity("di_15", "Film Camera Photo Walk", "Take turns choosing a framing theme for every block and develop the roll later.", "Creative", "MEDIUM", false),
        DateIdeaEntity("di_16", "Future Memory Scrapbook", "Print favorite snapshots, add tickets and doodles, and write tiny captions.", "Creative", "LOW", false),

        // Adventure (3)
        DateIdeaEntity("di_17", "Sunrise Ridge Hike", "Pack trail snacks and celebrate at the summit with a panoramic selfie.", "Adventure", "HIGH", false),
        DateIdeaEntity("di_18", "Kayak or Paddleboard Hour", "Rent a tandem kayak and drift along calm morning water together.", "Adventure", "HIGH", false),
        DateIdeaEntity("di_19", "Day-Trip Mystery Town", "Spin a map wheel within 90 minutes away and explore its main street on foot.", "Adventure", "HIGH", false),

        // Long Distance (3)
        DateIdeaEntity("di_20", "Synced Movie & Popcorn Call", "Press play on the exact same second and share live reactions over video.", "Long Distance", "LOW", true),
        DateIdeaEntity("di_21", "Same Recipe Video Dinner", "Cook the exact same pasta or stir-fry side-by-side on camera, then eat together.", "Long Distance", "MEDIUM", true),
        DateIdeaEntity("di_22", "Virtual Museum & Postcard", "Tour a world museum online and mail each other a postcard of your favorite piece.", "Long Distance", "LOW", true),

        // Budget (3)
        DateIdeaEntity("di_23", "Library Book Pick Challenge", "Pick a book for each other under $0 and read side-by-side at a park bench.", "Budget", "LOW", false),
        DateIdeaEntity("di_24", "Sunset Drive Playlist Swap", "Alternate choosing songs that match the sky while cruising scenic roads.", "Budget", "LOW", false),
        DateIdeaEntity("di_25", "DIY Trivia Night for Two", "Each write ten playful questions about your memories and keep score with snacks.", "Budget", "LOW", true),

        // Spontaneous (3)
        DateIdeaEntity("di_26", "Coin-Flip City Walk", "At every intersection flip a coin—heads turn right, tails turn left—for an hour.", "Spontaneous", "MEDIUM", false),
        DateIdeaEntity("di_27", "Late-Night Bakery Run", "Put on hoodies and grab warm croissants or cookies right before closing.", "Spontaneous", "LOW", false),
        DateIdeaEntity("di_28", "Thrift Store Outfit Dare", "Pick a $10 cozy outfit for each other and wear it straight to grab coffee.", "Spontaneous", "HIGH", false)
    )
}

/* Lovora Web — Serverless Peer-to-Peer PWA
 * Connects directly to the Lovora Android app via WebSocket (ws://<android-ip>:45822/ws)
 * using the exact same P2pEnvelope JSON protocol. Works offline/solo via localStorage too!
 */
(() => {
  'use strict';

  const STORAGE_KEY = 'lovora_web_state_v1';
  const P2P_TYPES = {
    HELLO: 'HELLO',
    HELLO_ACK: 'HELLO_ACK',
    PAIR_REJECTED: 'PAIR_REJECTED',
    HEARTBEAT: 'HEARTBEAT',
    COUPLE_META: 'COUPLE_META',
    TODO_UPSERT: 'TODO_UPSERT',
    PING: 'PING',
    THUMB_HOLD: 'THUMB_HOLD',
    DAILY_ANSWER: 'DAILY_ANSWER',
    INBOX_THREAD: 'INBOX_THREAD',
    INBOX_REPLY: 'INBOX_REPLY',
    DRAWING: 'DRAWING',
    DATE_IDEA_UPDATE: 'DATE_IDEA_UPDATE',
    GAME_STATE: 'GAME_STATE',
    FULL_SYNC: 'FULL_SYNC'
  };

  const DECKS = [
    { id: 'never_have_i_ever', title: 'Never Have I Ever', subtitle: 'Playful confessions and sweet surprises', isPremium: false },
    { id: 'green_or_red_flag', title: 'Green Flag or Red Flag?', subtitle: 'Test your relationship radar together', isPremium: false },
    { id: 'agree_or_disagree', title: 'Agree or Disagree?', subtitle: 'Hot takes and cozy debates for two', isPremium: false },
    { id: 'spill_the_tea', title: 'Spill The Tea', subtitle: 'Juicy memories and honest little truths', isPremium: false },
    { id: 'would_you_rather', title: 'Would You Rather?', subtitle: 'Two cozy options, one tough pick', isPremium: true },
    { id: 'deep_questions', title: 'Deep Questions', subtitle: 'Slow, meaningful late-night talks', isPremium: true }
  ];

  const QUESTIONS = [
    { id: 'nhie_1', deckId: 'never_have_i_ever', prompt: 'Never have I ever smiled at my phone in public reading a text from you.', format: 'THIS_OR_THAT', optionA: 'Guilty!', optionB: 'Never!' },
    { id: 'nhie_2', deckId: 'never_have_i_ever', prompt: 'Never have I ever replayed our favorite memory in my head just to fall asleep.', format: 'THIS_OR_THAT', optionA: 'Guilty!', optionB: 'Never!' },
    { id: 'nhie_3', deckId: 'never_have_i_ever', prompt: 'Never have I ever secretly practiced what I was going to say before calling you.', format: 'THIS_OR_THAT', optionA: 'Guilty!', optionB: 'Never!' },
    { id: 'nhie_4', deckId: 'never_have_i_ever', prompt: 'Never have I ever stolen a bite of your food after saying I wasn\'t hungry.', format: 'THIS_OR_THAT', optionA: 'Guilty!', optionB: 'Never!' },
    { id: 'nhie_5', deckId: 'never_have_i_ever', prompt: 'Never have I ever pretended to like a movie just because you loved it.', format: 'THIS_OR_THAT', optionA: 'Guilty!', optionB: 'Never!' },
    { id: 'nhie_6', deckId: 'never_have_i_ever', prompt: 'Never have I ever saved a silly screenshot of you just to cheer myself up later.', format: 'THIS_OR_THAT', optionA: 'Guilty!', optionB: 'Never!' },
    { id: 'nhie_7', deckId: 'never_have_i_ever', prompt: 'Never have I ever planned a surprise date in my head months before telling you.', format: 'THIS_OR_THAT', optionA: 'Guilty!', optionB: 'Never!' },
    { id: 'nhie_8', deckId: 'never_have_i_ever', prompt: 'Never have I ever fallen asleep mid-conversation while texting you.', format: 'THIS_OR_THAT', optionA: 'Guilty!', optionB: 'Never!' },
    { id: 'nhie_9', deckId: 'never_have_i_ever', prompt: 'Never have I ever bragged about you to a stranger.', format: 'THIS_OR_THAT', optionA: 'Guilty!', optionB: 'Never!' },
    { id: 'nhie_10', deckId: 'never_have_i_ever', prompt: 'Never have I ever bought snacks specifically thinking about your cravings.', format: 'THIS_OR_THAT', optionA: 'Guilty!', optionB: 'Never!' },

    { id: 'grf_1', deckId: 'green_or_red_flag', prompt: 'Leaving random voice notes just to share a tiny win from the day.', format: 'THIS_OR_THAT', optionA: 'Green Flag', optionB: 'Red Flag' },
    { id: 'grf_2', deckId: 'green_or_red_flag', prompt: 'Sending "text me when you get home" every single night.', format: 'THIS_OR_THAT', optionA: 'Green Flag', optionB: 'Red Flag' },
    { id: 'grf_3', deckId: 'green_or_red_flag', prompt: 'Ordering dessert for the table before even looking at mains.', format: 'THIS_OR_THAT', optionA: 'Green Flag', optionB: 'Red Flag' },
    { id: 'grf_4', deckId: 'green_or_red_flag', prompt: 'Remembering how your partner takes their coffee on day one.', format: 'THIS_OR_THAT', optionA: 'Green Flag', optionB: 'Red Flag' },
    { id: 'grf_5', deckId: 'green_or_red_flag', prompt: 'Refusing to start the next episode of a show without each other.', format: 'THIS_OR_THAT', optionA: 'Green Flag', optionB: 'Red Flag' },
    { id: 'grf_6', deckId: 'green_or_red_flag', prompt: 'Leaving twenty browser tabs open for future trip ideas together.', format: 'THIS_OR_THAT', optionA: 'Green Flag', optionB: 'Red Flag' },
    { id: 'grf_7', deckId: 'green_or_red_flag', prompt: 'Sharing your phone passcode without even being asked.', format: 'THIS_OR_THAT', optionA: 'Green Flag', optionB: 'Red Flag' },
    { id: 'grf_8', deckId: 'green_or_red_flag', prompt: 'Starting a playful debate over whether pineapple belongs on pizza.', format: 'THIS_OR_THAT', optionA: 'Green Flag', optionB: 'Red Flag' },
    { id: 'grf_9', deckId: 'green_or_red_flag', prompt: 'Sending memes at 2 AM with zero context.', format: 'THIS_OR_THAT', optionA: 'Green Flag', optionB: 'Red Flag' },
    { id: 'grf_10', deckId: 'green_or_red_flag', prompt: 'Keeping movie tickets and café receipts inside a journal.', format: 'THIS_OR_THAT', optionA: 'Green Flag', optionB: 'Red Flag' },

    { id: 'aod_1', deckId: 'agree_or_disagree', prompt: 'Breakfast for dinner beats a fancy restaurant any night.', format: 'THIS_OR_THAT', optionA: 'Agree', optionB: 'Disagree' },
    { id: 'aod_2', deckId: 'agree_or_disagree', prompt: 'A spontaneous road trip is better than a meticulously planned vacation.', format: 'THIS_OR_THAT', optionA: 'Agree', optionB: 'Disagree' },
    { id: 'aod_3', deckId: 'agree_or_disagree', prompt: 'Quiet mornings together are more romantic than big date nights.', format: 'THIS_OR_THAT', optionA: 'Agree', optionB: 'Disagree' },
    { id: 'aod_4', deckId: 'agree_or_disagree', prompt: 'Who is more likely to lose track of time in a bookstore?', format: 'GUESS_WHO', optionA: 'Me', optionB: 'Partner' },
    { id: 'aod_5', deckId: 'agree_or_disagree', prompt: 'Handwritten letters mean more than expensive gifts.', format: 'THIS_OR_THAT', optionA: 'Agree', optionB: 'Disagree' },
    { id: 'aod_6', deckId: 'agree_or_disagree', prompt: 'Rainy weather automatically makes cozy indoor dates ten times better.', format: 'THIS_OR_THAT', optionA: 'Agree', optionB: 'Disagree' },
    { id: 'aod_7', deckId: 'agree_or_disagree', prompt: 'Sharing headphones on a walk feels like a movie scene.', format: 'THIS_OR_THAT', optionA: 'Agree', optionB: 'Disagree' },
    { id: 'aod_8', deckId: 'agree_or_disagree', prompt: 'Homemade pizza night is unbeatable for a Friday evening.', format: 'THIS_OR_THAT', optionA: 'Agree', optionB: 'Disagree' },
    { id: 'aod_9', deckId: 'agree_or_disagree', prompt: 'Taking blurry candid photos captures memories better than posed ones.', format: 'THIS_OR_THAT', optionA: 'Agree', optionB: 'Disagree' },
    { id: 'aod_10', deckId: 'agree_or_disagree', prompt: 'Every couple needs a secret inside joke nobody else understands.', format: 'THIS_OR_THAT', optionA: 'Agree', optionB: 'Disagree' },

    { id: 'stt_1', deckId: 'spill_the_tea', prompt: 'What was your honest very first impression of me?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'stt_2', deckId: 'spill_the_tea', prompt: 'Who takes longer to get ready when we\'re running late?', format: 'GUESS_WHO', optionA: 'Me', optionB: 'Partner' },
    { id: 'stt_3', deckId: 'spill_the_tea', prompt: 'What tiny habit of mine secretly makes you laugh every time?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'stt_4', deckId: 'spill_the_tea', prompt: 'Who is more likely to cry during an animated movie?', format: 'GUESS_WHO', optionA: 'Me', optionB: 'Partner' },
    { id: 'stt_5', deckId: 'spill_the_tea', prompt: 'What\'s one song that instantly reminds you of us?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'stt_6', deckId: 'spill_the_tea', prompt: 'If we could teleport to any café right now, where would we go?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'stt_7', deckId: 'spill_the_tea', prompt: 'Who says "let\'s sleep early" and then stays up scrolling the longest?', format: 'GUESS_WHO', optionA: 'Me', optionB: 'Partner' },
    { id: 'stt_8', deckId: 'spill_the_tea', prompt: 'What\'s a compliment I gave you that you still think about?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'stt_9', deckId: 'spill_the_tea', prompt: 'Which meal that we\'ve shared lives rent-free in your memory?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'stt_10', deckId: 'spill_the_tea', prompt: 'What\'s the most adorable thing I do without realizing it?', format: 'OPEN', optionA: '', optionB: '' },

    { id: 'wyr_1', deckId: 'would_you_rather', prompt: 'Spend a whole weekend in a cozy mountain cabin or a sunlit coastal town?', format: 'THIS_OR_THAT', optionA: 'Mountain Cabin', optionB: 'Coastal Town' },
    { id: 'wyr_2', deckId: 'would_you_rather', prompt: 'Cook a three-course meal together or picnic under the stars?', format: 'THIS_OR_THAT', optionA: 'Cook Together', optionB: 'Starry Picnic' },
    { id: 'wyr_3', deckId: 'would_you_rather', prompt: 'Slow dance in the kitchen or catch the sunrise from a rooftop?', format: 'THIS_OR_THAT', optionA: 'Kitchen Dance', optionB: 'Sunrise Rooftop' },
    { id: 'wyr_4', deckId: 'would_you_rather', prompt: 'Have unlimited flights together or a dream home with a garden?', format: 'THIS_OR_THAT', optionA: 'Unlimited Flights', optionB: 'Dream Home' },
    { id: 'wyr_5', deckId: 'would_you_rather', prompt: 'Re-live our first date or fast-forward ten years for one afternoon?', format: 'THIS_OR_THAT', optionA: 'First Date', optionB: '10 Years Ahead' },
    { id: 'wyr_6', deckId: 'would_you_rather', prompt: 'Only watch comedies together or only watch mystery thrillers?', format: 'THIS_OR_THAT', optionA: 'Comedies', optionB: 'Thrillers' },
    { id: 'wyr_7', deckId: 'would_you_rather', prompt: 'Have a week with zero phones together or a spontaneous overnight train trip?', format: 'THIS_OR_THAT', optionA: 'Zero Phones', optionB: 'Night Train' },
    { id: 'wyr_8', deckId: 'would_you_rather', prompt: 'Always share desserts or always get two separate favorites?', format: 'THIS_OR_THAT', optionA: 'Share Dessert', optionB: 'Two Favorites' },
    { id: 'wyr_9', deckId: 'would_you_rather', prompt: 'Host Sunday brunch for friends or keep Sundays just for the two of us?', format: 'THIS_OR_THAT', optionA: 'Sunday Brunch', optionB: 'Just Us Two' },
    { id: 'wyr_10', deckId: 'would_you_rather', prompt: 'Learn pottery together or take a weekend baking class?', format: 'THIS_OR_THAT', optionA: 'Pottery Class', optionB: 'Baking Class' },

    { id: 'dq_1', deckId: 'deep_questions', prompt: 'When do you feel most deeply understood and safe with me?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'dq_2', deckId: 'deep_questions', prompt: 'What small ritual would you love us to start this season?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'dq_3', deckId: 'deep_questions', prompt: 'How have we changed each other for the better since day one?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'dq_4', deckId: 'deep_questions', prompt: 'What dream for our future excites you the most right now?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'dq_5', deckId: 'deep_questions', prompt: 'When life feels overwhelming, how can I best show up for you?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'dq_6', deckId: 'deep_questions', prompt: 'What\'s one chapter of your past that shaped how you love today?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'dq_7', deckId: 'deep_questions', prompt: 'Which version of a quiet Sunday feels like pure happiness to you?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'dq_8', deckId: 'deep_questions', prompt: 'What fear feels lighter simply because we\'re on the same team?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'dq_9', deckId: 'deep_questions', prompt: 'If we wrote a letter to ourselves five years from now, what would it say?', format: 'OPEN', optionA: '', optionB: '' },
    { id: 'dq_10', deckId: 'deep_questions', prompt: 'What is something you\'re proud of us for navigating together?', format: 'OPEN', optionA: '', optionB: '' }
  ];

  const SEED_DATES = [
    { id: 'di_1', title: 'Golden Hour Botanical Walk', description: 'Bring iced drinks and stroll slowly through the quietest garden paths before sunset.', category: 'Outdoor', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_2', title: 'Lakeside Blanket Picnic', description: 'Pack fresh fruit, sourdough, and a card game for an unhurried afternoon by the water.', category: 'Outdoor', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_3', title: 'Sunrise Lookout Coffee', description: 'Wake up early with thermoses of warm coffee and watch the city turn gold.', category: 'Outdoor', energyLevel: 'MEDIUM', isLongDistance: false },
    { id: 'di_4', title: 'Neighborhood Bike Loop', description: 'Pick two cafés on the map and cruise between them exploring side streets.', category: 'Outdoor', energyLevel: 'HIGH', isLongDistance: false },
    { id: 'di_5', title: 'Living Room Blanket Fort', description: 'String fairy lights, stack every pillow, and queue up a comfort movie double feature.', category: 'Cozy Night In', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_6', title: 'Candlelit Vinyl & Board Games', description: 'Light a cedar candle, play full albums start-to-finish, and duel at two-player games.', category: 'Cozy Night In', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_7', title: 'At-Home Spa & Face Masks', description: 'Put on soft robes, warm towels, relaxing playlists, and unwind completely.', category: 'Cozy Night In', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_8', title: 'Midnight Stargazing Balcony', description: 'Wrap up in thick blankets, name constellations, and trade wish-list dreams.', category: 'Cozy Night In', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_9', title: 'Blindfold Taste Test', description: 'Each pick three fun snacks or sparkling drinks and guess the flavors blindfolded.', category: 'Foodie', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_10', title: 'Handmade Pasta & Tiramisu', description: 'Roll fresh dough together with flour everywhere and finish with espresso dessert.', category: 'Foodie', energyLevel: 'MEDIUM', isLongDistance: false },
    { id: 'di_11', title: 'Taco & Gelato Crawl', description: 'Walk to one spot for street tacos and another for the best scoop nearby.', category: 'Foodie', energyLevel: 'MEDIUM', isLongDistance: false },
    { id: 'di_12', title: 'Farmers Market Brunch', description: 'Pick one mystery ingredient each at the market and invent a brunch plate.', category: 'Foodie', energyLevel: 'MEDIUM', isLongDistance: false },
    { id: 'di_13', title: 'Swap Canvas Portrait Night', description: 'Paint each other in 20 minutes with a timer, then reveal at the exact same moment.', category: 'Creative', energyLevel: 'LOW', isLongDistance: true },
    { id: 'di_14', title: 'Clay Trinket Dish Making', description: 'Grab air-dry clay and sculpt ring dishes, tiny mugs, or desk buddies together.', category: 'Creative', energyLevel: 'MEDIUM', isLongDistance: false },
    { id: 'di_15', title: 'Film Camera Photo Walk', description: 'Take turns choosing a framing theme for every block and develop the roll later.', category: 'Creative', energyLevel: 'MEDIUM', isLongDistance: false },
    { id: 'di_16', title: 'Future Memory Scrapbook', description: 'Print favorite snapshots, add tickets and doodles, and write tiny captions.', category: 'Creative', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_17', title: 'Sunrise Ridge Hike', description: 'Pack trail snacks and celebrate at the summit with a panoramic selfie.', category: 'Adventure', energyLevel: 'HIGH', isLongDistance: false },
    { id: 'di_18', title: 'Kayak or Paddleboard Hour', description: 'Rent a tandem kayak and drift along calm morning water together.', category: 'Adventure', energyLevel: 'HIGH', isLongDistance: false },
    { id: 'di_19', title: 'Day-Trip Mystery Town', description: 'Spin a map wheel within 90 minutes away and explore its main street on foot.', category: 'Adventure', energyLevel: 'HIGH', isLongDistance: false },
    { id: 'di_20', title: 'Synced Movie & Popcorn Call', description: 'Press play on the exact same second and share live reactions over video.', category: 'Long Distance', energyLevel: 'LOW', isLongDistance: true },
    { id: 'di_21', title: 'Same Recipe Video Dinner', description: 'Cook the exact same pasta or stir-fry side-by-side on camera, then eat together.', category: 'Long Distance', energyLevel: 'MEDIUM', isLongDistance: true },
    { id: 'di_22', title: 'Virtual Museum & Postcard', description: 'Tour a world museum online and mail each other a postcard of your favorite piece.', category: 'Long Distance', energyLevel: 'LOW', isLongDistance: true },
    { id: 'di_23', title: 'Library Book Pick Challenge', description: 'Pick a book for each other under $0 and read side-by-side at a park bench.', category: 'Budget', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_24', title: 'Sunset Drive Playlist Swap', description: 'Alternate choosing songs that match the sky while cruising scenic roads.', category: 'Budget', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_25', title: 'DIY Trivia Night for Two', description: 'Each write ten playful questions about your memories and keep score with snacks.', category: 'Budget', energyLevel: 'LOW', isLongDistance: true },
    { id: 'di_26', title: 'Coin-Flip City Walk', description: 'At every intersection flip a coin—heads turn right, tails turn left—for an hour.', category: 'Spontaneous', energyLevel: 'MEDIUM', isLongDistance: false },
    { id: 'di_27', title: 'Late-Night Bakery Run', description: 'Put on hoodies and grab warm croissants or cookies right before closing.', category: 'Spontaneous', energyLevel: 'LOW', isLongDistance: false },
    { id: 'di_28', title: 'Thrift Store Outfit Dare', description: 'Pick a $10 cozy outfit for each other and wear it straight to grab coffee.', category: 'Spontaneous', energyLevel: 'HIGH', isLongDistance: false }
  ];

  const DRAW_PROMPTS = [
    ['Coffee Cup', 'Morning ritual drink'],
    ['Paper Airplane', 'Folded note that flies'],
    ['Crescent Moon', 'Night sky curve'],
    ['Strawberry', 'Sweet red berry'],
    ['Rain Umbrella', 'Stay dry together'],
    ['Hot Air Balloon', 'Floating pastel basket'],
    ['Campfire', 'Cozy outdoor warmth'],
    ['Sunflower', 'Follows the sunlight'],
    ['Lighthouse', 'Coastal guiding beam'],
    ['Sailboat', 'Drifts with the breeze']
  ];

  const DRAW_PACKS = {
    COZY: DRAW_PROMPTS,
    DATE: [
      ['Red Wine', 'Candlelit dinner pour'],
      ['Slow Dance', 'Spinning in the kitchen'],
      ['Rose Bouquet', 'Classic romantic surprise'],
      ['Polaroid', 'Instant memory snapshot'],
      ['Rooftop View', 'City lights at midnight'],
      ['Movie Ticket', 'Front row date night'],
      ['Hotel Key', 'Weekend escape door'],
      ['Vinyl Record', 'Soft crackling playlist'],
      ['Chocolate Box', 'Sweetest gift']
    ],
    SPICY: [
      ['Lipstick Mark', 'Left behind after a kiss'],
      ['Bubble Bath', 'Warm foam and candles'],
      ['Silk Scarf', 'Playful blindfold prop'],
      ['Massage Oil', 'Relaxing late-night treat'],
      ['Midnight Kiss', 'When the clock strikes 12'],
      ['Secret Wink', 'Across a crowded room'],
      ['Strawberries', 'Dipped in dark chocolate'],
      ['Scented Candle', 'Sets the mood'],
      ['Do Not Disturb', 'Hung on the door handle']
    ]
  };

  const TOD_TRUTHS = {
    SWEET: [
      'What small thing I did recently made you fall for me all over again?',
      'When did you first realize you wanted me to be more than a friend?',
      'Which memory of us always makes you smile on a tough day?',
      'What is your favorite way to be comforted when you feel tired?',
      'What song instantly reminds you of one of our best moments?',
      'If we could re-live one day together right now, which day is it?',
      'What future trip or home moment excites you most with me?',
      'When do you feel the safest and most seen by me?'
    ],
    FLIRTY: [
      'What outfit of mine makes it hardest for you to focus?',
      'When was the last time you wanted to kiss me in the middle of a crowd?',
      'What\'s a secret crush-like thought you had about me this week?',
      'Which part of my smile, voice, or touch drives you crazy first?',
      'What\'s one flirty text you almost sent me today but held back?',
      'Where is your favorite unexpected place for me to kiss you?',
      'What\'s the hottest moment you remember from our dates so far?',
      'If I gave you 30 seconds of no-rules attention right now, how would you start?'
    ],
    SPICY: [
      'What is one romantic fantasy or date-night scenario you\'ve been shy to suggest?',
      'Do you prefer slow teasing build-up or bold, can\'t-wait energy?',
      'What is something I do without realizing that instantly turns you on?',
      'Which of our kisses or late nights still lives rent-free in your mind?',
      'Where on your body is your favorite surprise spot to be kissed or traced?',
      'What\'s the boldest thing you\'ve ever wanted to whisper to me in public?',
      'If we locked our phones away for a whole night with no interruptions, what\'s the plan?',
      'Describe our ideal after-midnight moment in just three words.'
    ]
  };

  const TOD_DARES = {
    SWEET: [
      'Give me a genuine 15-second hug or send a sweet voice note explaining why you appreciate me.',
      'Share three specific things you adore about me without pausing.',
      'Write a two-line love note in our Inbox right now.',
      'Plan our next mini-date in under 30 seconds — day, vibe, and treat.',
      'Hold my gaze for 20 seconds without laughing (or send your softest selfie).',
      'Give me a gentle hand or forehead kiss (or draw a heart doodle right now).'
    ],
    FLIRTY: [
      'Whisper the cheekiest compliment you can think of in my ear (or send a voice note).',
      'Send your best flirty selfie right now — no retakes allowed.',
      'Give me a slow 20-second kiss right on the cheek, hand, or lips — your pick.',
      'Describe in one sentence what you\'d do if we were alone on a rainy rooftop right now.',
      'Let me pick your nickname for the rest of tonight.',
      'Type the boldest pickup line you can invent using my name.'
    ],
    SPICY: [
      'Give me a slow 30-second neck or shoulder massage — take your time.',
      'Lean in close and whisper the exact words you want to hear from me tonight.',
      'Switch to our Roleplay game and play out one full scene in character.',
      'Send a teasing countdown message telling me what I owe you next time we\'re alone.',
      'Describe our hottest night-in fantasy in two teasing sentences.',
      'Your turn ends with a secret dare you invent for me — keep it unforgettable.'
    ]
  };

  const ROLEPLAYS = [
    { id: 'rp_1', title: 'Midnight Rooftop Bar', category: 'SPICY', vibe: 'FLIRTY', setting: 'Two strangers lock eyes under warm string lights while a slow song plays over the city.', roleA: 'Mystery Stranger', roleB: 'Charismatic Bartender', opener: 'You look like someone who orders something strong and knows how to keep a secret.', twists: ['Twist: Closing time hits early — only two seats remain on the terrace.', 'Twist: Suddenly it starts pouring rain and you share one umbrella.', 'Twist: You slip a napkin with a dare across the bar.'] },
    { id: 'rp_2', title: 'Rainy Bookshop Hideaway', category: 'ROMANTIC', vibe: 'COZY', setting: 'A summer storm traps both of you in a tiny candlelit bookshop after hours.', roleA: 'Lost Traveler', roleB: 'Bookshop Keeper', opener: 'Looks like the rain decided you\'re staying here a little longer… want some tea?', twists: ['Twist: The lights flicker out and only one lantern remains.', 'Twist: You both reach for the same love poem book at once.', 'Twist: You find a handwritten note inside page 42.'] },
    { id: 'rp_3', title: 'First-Class Night Flight', category: 'SPICY', vibe: 'SPICY', setting: 'Overnight flight, dimmed cabin lights, two seatmates who instantly hit it off.', roleA: 'Bold Jet-Setter', roleB: 'Shy Architect', opener: 'Normally I sleep the whole flight, but I have a feeling you\'re better company than a movie.', twists: ['Twist: Turbulence hits and one grabs the other\'s hand.', 'Twist: You share one blanket and one pair of headphones.', 'Twist: The crew brings champagne for a surprise toast.'] },
    { id: 'rp_4', title: 'Secret Art Gallery Heist', category: 'PLAYFUL', vibe: 'PLAYFUL', setting: 'Two charming rivals bump into each other admiring the same painting after closing.', roleA: 'Smooth Thief', roleB: 'Undercover Detective', opener: 'Funny meeting you here… should I hand over the key or ask you to dance first?', twists: ['Twist: Security footsteps echo — hide close together.', 'Twist: You realize you\'re both after the same secret letter.', 'Twist: Winner gets to demand any dare after escaping.'] },
    { id: 'rp_5', title: 'Hotel Penthouse Check-In', category: 'SPICY', vibe: 'SPICY', setting: 'Pretend you\'ve never met while checking into a luxury weekend suite.', roleA: 'VIP Guest', roleB: 'Private Concierge', opener: 'Welcome to the top floor. Tell me your mood tonight and I\'ll arrange everything.', twists: ['Twist: The balcony hot tub is already heated under the stars.', 'Twist: Strawberries and sparkling cider arrive at the door.', 'Twist: No phones allowed past this doorway for an hour.'] },
    { id: 'rp_6', title: 'Late-Night Chef\'s Kitchen', category: 'ROMANTIC', vibe: 'FLIRTY', setting: 'One of you is cooking a midnight dish when the other sneaks in for a taste.', roleA: 'Midnight Chef', roleB: 'Hungry Intruder', opener: 'Hands off the spoon — if you want a bite, you have to earn it.', twists: ['Twist: A smudge of flour lands right on someone\'s cheek.', 'Twist: Slow jazz plays while the sauce simmers.', 'Twist: Feed each other blindfolded and guess the spice.'] },
    { id: 'rp_7', title: 'Masquerade Ball Encounter', category: 'SPICY', vibe: 'SPICY', setting: 'Candlelit ballroom, velvet masks, and a mysterious waltz where names aren\'t allowed.', roleA: 'Masked Duchess/Duke', roleB: 'Enigmatic Dancer', opener: 'I don\'t need to see your face to know you\'re trouble. One dance?', twists: ['Twist: Midnight chimes — confess one secret before unmasking.', 'Twist: Slip out onto the moonlit garden balcony together.', 'Twist: Trade one lingering whisper before the song ends.'] },
    { id: 'rp_8', title: 'Stargazing Cabin Snowed In', category: 'ROMANTIC', vibe: 'COZY', setting: 'A surprise snowfall locks the cabin driveway with a crackling fire and wool blankets.', roleA: 'Fireside Dreamer', roleB: 'Mountain Host', opener: 'Looks like the roads are closed until morning. Any complaints?', twists: ['Twist: Play three rounds of Truth or Dare by the fire.', 'Twist: Hot cocoa turns into a slow kiss contest.', 'Twist: Write one wish for each other for next winter.'] }
  ];

  const DICE_DECKS = {
    SWEET: { a: ['Hold', 'Kiss', 'Compliment', 'Cuddle', 'Trace', 'Warm'], t: ['Hand', 'Forehead', 'Cheek', 'Shoulder', 'Nose', 'Fingers'], d: ['10 seconds', '20 seconds', 'Eyes closed', '3 times', 'While smiling', 'In silence'] },
    FLIRTY: { a: ['Kiss', 'Whisper to', 'Trace', 'Nibble gently', 'Tease', 'Slow kiss'], t: ['Lips', 'Ear', 'Neck', 'Collarbone', 'Wrist', 'Cheek'], d: ['15 seconds', '30 seconds', 'Slow motion', 'Eyes closed', 'Until they laugh', 'Twice'] },
    SPICY: { a: ['Deep kiss', 'Trace slowly', 'Whisper to', 'Massage', 'Gentle bite', 'Warm breath on'], t: ['Neck', 'Ear', 'Lips', 'Collarbone', 'Lower back', 'Waist'], d: ['20 seconds', '45 seconds', 'Teasingly slow', 'Blindfolded', 'No hands', 'Until they gasp'] }
  };

  const ROULETTE_SEGMENTS = {
    SWEET: ['3 Sweet Compliments', '1-Min Cuddle', 'Forehead Kiss', 'Plan Next Date', 'Favorite Memory', 'Slow Song Dance', 'Hand Massage', 'Love Note Gift'],
    FLIRTY: ['Flirty Voice Note', '20s Eye Stare', 'Whisper a Secret', 'Cheek or Lip Kiss', 'Pick a Nickname', 'Bold Selfie Swap', 'Trace My Hand', 'Surprise Compliment'],
    SPICY: ['30s Neck Massage', 'Slow Kiss Pause', 'Secret Fantasy', 'Blindfold Touch', 'Play a Roleplay', 'Teasing Dare', '3 Things I Crave', 'Midnight Promise']
  };

  const BRUSH_COLORS = ['#C85A6B', '#2B1F22', '#557C70', '#D18E39', '#5C729B', '#E79FA8'];

  const todayEpochDay = () => {
    const now = new Date();
    const tzOffsetMs = -now.getTimezoneOffset() * 60000;
    return Math.floor((now.getTime() + tzOffsetMs) / 86400000);
  };
  const epochToKey = (d) => {
    const dt = new Date(d * 86400000);
    return `${dt.getUTCFullYear()}-${String(dt.getUTCMonth() + 1).padStart(2, '0')}-${String(dt.getUTCDate()).padStart(2, '0')}`;
  };
  const uid = (p) => `${p}_${Math.random().toString(36).slice(2, 10)}`;
  const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  function defaultState() {
    const today = todayEpochDay();
    const dateKey = epochToKey(today);
    const freeQs = QUESTIONS.filter((q) => !DECKS.find((d) => d.id === q.deckId)?.isPremium);
    const dq = freeQs[Math.abs(today) % freeQs.length];
    const dqDeck = DECKS.find((d) => d.id === dq.deckId);
    const params = new URLSearchParams(window.location.search);
    const isServedByHost = window.location.protocol.startsWith('http') &&
      (window.location.port === '45822' ||
       /lhr\.life|lhrtunnel\.link|pinggy|serveo|ngrok|trycloudflare\.com|loca\.lt/i.test(window.location.hostname));
    return {
      tab: 'home',
      inboxSeg: 'questions',
      gameSeg: 'TOD',
      dgPack: 'COZY',
      dateSeg: 'explore',
      dateCat: 'All',
      dateEnergy: 'ALL',
      dateLD: false,
      myDeviceId: uid('web'),
      myName: 'Web Partner',
      partnerName: 'Partner',
      myStatus: 'On Lovora Web',
      partnerStatus: 'Pair with Android host to sync live',
      hostAddress: isServedByHost ? window.location.host : '',
      pairingCode: (params.get('code') || '').toUpperCase().slice(0, 6),
      startDateEpochDay: today - 120,
      streakCount: 0,
      missedStreakCount: 0,
      lastStreakDateEpochDay: 0,
      gemBalance: 20,
      lastDailyGemDateEpochDay: today,
      isPremium: false,
      sharedPhotoBase64: '',
      sharedPhotoUrl: '',
      myHoldTimestamp: 0,
      partnerHoldTimestamp: 0,
      winsTttMe: 0, winsTttPartner: 0,
      winsC4Me: 0, winsC4Partner: 0,
      winsDgMe: 0, winsDgPartner: 0,
      activeGameInvite: '',
      todos: [],
      pings: [],
      dailyAnswers: {
        [`daily_${dateKey}`]: {
          id: `daily_${dateKey}`, questionId: dq.id, deckId: dq.deckId,
          deckTitle: dqDeck.title, prompt: dq.prompt, format: dq.format,
          optionA: dq.optionA, optionB: dq.optionB, dateKey,
          myAnswer: '', partnerAnswer: '', myAnsweredAt: 0, partnerAnsweredAt: 0, isRevealed: false, updatedAt: 0
        }
      },
      threads: [],
      replies: [],
      latestDrawing: null,
      dateMeta: {},
      ttt: { board: Array(9).fill(''), nextSymbol: 'X', winnerSymbol: '', winningIndices: [] },
      c4: { cols: 7, rows: 6, board: Array(42).fill(''), nextColor: 'R', winnerColor: '', winningIndices: [], lastDropIndex: -1 },
      dg: { word: DRAW_PROMPTS[0][0], hint: DRAW_PROMPTS[0][1], drawerRole: 'WEB', strokes: [], guesses: [], solvedBy: '' },
      tod: { heatLevel: 'FLIRTY', activeType: '', currentPrompt: '', turnName: '', completedCount: 0, history: [], customPrompts: [] },
      rp: { category: 'ALL', ...ROLEPLAYS[0], scenarioId: ROLEPLAYS[0].id, activeTwist: '', swappedRoles: false, messages: [] },
      dice: { heatLevel: 'FLIRTY', action: 'Whisper', target: 'Ear', duration: '15 seconds', rolledBy: '', rollCount: 0, history: [] },
      roulette: { heatLevel: 'FLIRTY', selectedIndex: -1, rotationDegrees: 0, lastResult: '', spunBy: '', completed: false, spinCount: 0 }
    };
  }

  let state = (() => {
    try {
      const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null');
      if (saved && saved.myDeviceId) {
        const base = defaultState();
        const merged = { ...base, ...saved };
        const params = new URLSearchParams(window.location.search);
        if (params.get('code')) merged.pairingCode = params.get('code').toUpperCase().slice(0, 6);
        const h = window.location.hostname || '';
        if (window.location.port === '45822' || /lhr\.life|lhrtunnel\.link|pinggy|serveo|ngrok|trycloudflare\.com|loca\.lt/i.test(h)) {
          merged.hostAddress = window.location.host;
        }
        return merged;
      }
    } catch {}
    return defaultState();
  })();

  let ws = null;
  let wsStatus = 'offline'; // 'offline' | 'connecting' | 'connected'
  let heartbeatTimer = null;
  let reconnectTimer = null;
  let reconnectAttempt = 0;
  let manualDisconnect = false;
  let lastServerActivityAt = 0;
  let activeThreadId = null;
  let activeThreadRefresh = null;
  let toastTimer = null;
  let thumbHolding = false;
  let thumbMatchPulse = false;

  const save = () => {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(state)); } catch {}
  };

  function showToast(title, subtitle) {
    const el = document.getElementById('toast');
    if (!el) return;
    el.innerHTML = `<span style="font-size:20px;color:var(--primary)">♥</span><div><div style="font-weight:700;font-size:13.5px">${esc(title)}</div><div style="font-size:12px;color:var(--muted)">${esc(subtitle || '')}</div></div>`;
    el.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add('hidden'), 3200);
  }

  function playWarmChime() {
    try {
      const ctx = new (window.AudioContext || window.webkitAudioContext)();
      const notes = [523.25, 659.25, 783.99, 987.77];
      const now = ctx.currentTime;
      notes.forEach((f, idx) => {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'sine';
        osc.frequency.value = f;
        gain.gain.setValueAtTime(0.001, now);
        gain.gain.linearRampToValueAtTime(idx === 0 ? 0.14 : 0.08, now + 0.04);
        gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.9);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(now);
        osc.stop(now + 0.95);
      });
    } catch {}
    if (navigator.vibrate) navigator.vibrate([70, 50, 120]);
  }

  function isLiveConnected() {
    return wsStatus === 'connected';
  }

  // ---------- WebSocket P2P Sync Engine ----------
  function sendEnv(type, payloadObj) {
    if (!ws || ws.readyState !== WebSocket.OPEN) return;
    const env = {
      type,
      senderDeviceId: state.myDeviceId,
      senderName: state.myName,
      pairingCode: state.pairingCode.toUpperCase(),
      payloadJson: typeof payloadObj === 'string' ? payloadObj : JSON.stringify(payloadObj || {}),
      timestamp: Date.now()
    };
    ws.send(JSON.stringify(env));
  }

  function scheduleReconnect() {
    if (manualDisconnect) return;
    if (!state.hostAddress || !state.pairingCode || state.pairingCode.length !== 6) return;
    clearTimeout(reconnectTimer);
    const delay = Math.min(10000, 1500 * Math.pow(2, Math.min(reconnectAttempt, 3)));
    reconnectAttempt++;
    reconnectTimer = setTimeout(() => {
      if (!manualDisconnect && (!ws || ws.readyState === WebSocket.CLOSED)) {
        connectToHost(state.hostAddress, state.pairingCode, true);
      }
    }, delay);
  }

  function connectToHost(hostAddr, code, isAutoRetry) {
    if (!isAutoRetry) {
      manualDisconnect = false;
      reconnectAttempt = 0;
    }
    clearTimeout(reconnectTimer);
    clearInterval(heartbeatTimer);
    if (ws) {
      const old = ws;
      ws = null;
      old.onclose = null;
      old.onerror = null;
      try { old.close(); } catch {}
    }
    const rawAddr = (hostAddr || '').trim();
    const isExplicitSecure = /^https:\/\//i.test(rawAddr) || /^wss:\/\//i.test(rawAddr) ||
      /lhr\.life|lhrtunnel\.link|pinggy|serveo|ngrok|trycloudflare\.com|loca\.lt|localhost\.run/i.test(rawAddr) ||
      window.location.protocol === 'https:';
    const cleanAddr = rawAddr
      .replace(/^https?:\/\//i, '')
      .replace(/^wss?:\/\//i, '')
      .split('?')[0]
      .replace(/\/.*$/, '');
    const cleanCode = (code || '').trim().toUpperCase();
    if (!cleanAddr || cleanCode.length !== 6) {
      if (!isAutoRetry) showToast('Enter host/tunnel URL & 6-char code', 'Example: https://xxx.lhr.life or 192.168.1.5:45822');
      return;
    }
    state.hostAddress = cleanAddr;
    state.pairingCode = cleanCode;
    save();
    wsStatus = 'connecting';
    render();

    const wsProto = isExplicitSecure ? 'wss:' : 'ws:';
    const url = `${wsProto}//${cleanAddr}/ws`;
    let socket;
    try {
      socket = new WebSocket(url);
      ws = socket;
    } catch (e) {
      wsStatus = 'offline';
      if (!isAutoRetry) showToast('Invalid host address', cleanAddr);
      render();
      return;
    }

    socket.onopen = () => {
      if (ws !== socket) return;
      reconnectAttempt = 0;
      lastServerActivityAt = Date.now();
      sendEnv(P2P_TYPES.HELLO, {
        coupleId: `cpl_${cleanCode.toLowerCase()}`,
        startDateEpochDay: state.startDateEpochDay,
        statusText: state.myStatus,
        isPremium: state.isPremium
      });
      clearInterval(heartbeatTimer);
      heartbeatTimer = setInterval(() => {
        if (!ws || ws.readyState !== WebSocket.OPEN) return;
        // Skip stale check while tab is hidden (mobile browsers throttle timers in background)
        if (!document.hidden && lastServerActivityAt > 0 && Date.now() - lastServerActivityAt > 90000) {
          try { ws.close(); } catch {}
          return;
        }
        sendEnv(P2P_TYPES.HEARTBEAT, '');
      }, 10000);
    };

    socket.onmessage = (ev) => {
      if (ws !== socket) return;
      lastServerActivityAt = Date.now();
      try {
        const env = JSON.parse(ev.data);
        if (env.senderDeviceId === state.myDeviceId) return;
        handleIncoming(env);
      } catch {}
    };

    socket.onclose = () => {
      if (ws !== socket) return;
      clearInterval(heartbeatTimer);
      const wasConnected = wsStatus === 'connected';
      ws = null;
      if (manualDisconnect) {
        wsStatus = 'offline';
        render();
        return;
      }
      wsStatus = 'connecting';
      if (wasConnected) showToast('Reconnecting to phone…', 'Keeping your session alive automatically');
      render();
      scheduleReconnect();
    };

    socket.onerror = () => {
      if (ws !== socket) return;
      if (!isAutoRetry && reconnectAttempt === 0) {
        showToast('Reaching Android host…', `Retrying connection to ${cleanAddr}`);
      }
    };
  }

  function disconnectHost(isManual) {
    if (isManual) manualDisconnect = true;
    clearTimeout(reconnectTimer);
    clearInterval(heartbeatTimer);
    if (ws) {
      const old = ws;
      ws = null;
      old.onclose = null;
      old.onerror = null;
      try { old.close(); } catch {}
    }
    wsStatus = 'offline';
  }

  function buildFullSyncPayload() {
    return {
      meta: {
        startDateEpochDay: state.startDateEpochDay,
        statusText: state.myStatus,
        partnerName: state.myName,
        streakCount: state.streakCount,
        lastStreakDateEpochDay: state.lastStreakDateEpochDay,
        isPremium: state.isPremium,
        sharedPhotoBase64: state.sharedPhotoBase64 || null,
        sharedPhotoUrl: state.sharedPhotoUrl || null,
        winsTtt: state.winsTttMe,
        winsC4: state.winsC4Me,
        winsDg: state.winsDgMe,
        updatedAt: Date.now()
      },
      todos: state.todos,
      dailyAnswers: Object.values(state.dailyAnswers)
        .filter((a) => a.myAnswer)
        .map((a) => ({
          id: a.id, questionId: a.questionId, deckId: a.deckId, deckTitle: a.deckTitle,
          prompt: a.prompt, format: a.format, optionA: a.optionA || '', optionB: a.optionB || '',
          dateKey: a.dateKey, senderAnswer: a.myAnswer, senderAnsweredAt: a.myAnsweredAt, updatedAt: a.updatedAt
        })),
      threads: state.threads.map((t) => ({
        id: t.id, type: t.type, title: t.title, prompt: t.prompt,
        senderAnswer: t.myAnswer || '', receiverAnswer: t.partnerAnswer || '',
        createdAt: t.createdAt, updatedAt: t.updatedAt
      })),
      replies: state.replies,
      latestDrawing: state.latestDrawing,
      dateIdeas: Object.entries(state.dateMeta).filter(([, m]) => m.isSavedToBucket).map(([id, m]) => ({
        id, isSavedToBucket: m.isSavedToBucket, bucketStatus: m.bucketStatus, targetDate: m.targetDate || '', updatedAt: m.updatedAt
      })),
      games: [
        { id: 'TTT', stateJson: JSON.stringify(state.ttt), currentTurnDeviceId: state.myDeviceId, winnerLabel: '', isActive: true, updatedAt: Date.now() },
        { id: 'C4', stateJson: JSON.stringify(state.c4), currentTurnDeviceId: state.myDeviceId, winnerLabel: '', isActive: true, updatedAt: Date.now() },
        { id: 'DG', stateJson: JSON.stringify(state.dg), currentTurnDeviceId: state.myDeviceId, winnerLabel: '', isActive: true, updatedAt: Date.now() },
        { id: 'TOD', stateJson: JSON.stringify(state.tod), currentTurnDeviceId: state.myDeviceId, winnerLabel: '', isActive: true, updatedAt: Date.now() },
        { id: 'RP', stateJson: JSON.stringify(state.rp), currentTurnDeviceId: state.myDeviceId, winnerLabel: '', isActive: true, updatedAt: Date.now() },
        { id: 'DICE', stateJson: JSON.stringify(state.dice), currentTurnDeviceId: state.myDeviceId, winnerLabel: '', isActive: true, updatedAt: Date.now() },
        { id: 'ROULETTE', stateJson: JSON.stringify(state.roulette), currentTurnDeviceId: state.myDeviceId, winnerLabel: '', isActive: true, updatedAt: Date.now() }
      ]
    };
  }

  function handleIncoming(env) {
    let data = {};
    if (env.payloadJson) {
      try { data = JSON.parse(env.payloadJson); } catch { data = {}; }
    }
    switch (env.type) {
      case P2P_TYPES.PAIR_REJECTED:
        showToast('Pairing code mismatch', 'Check the 6-character code on the Android app');
        disconnectHost(true);
        break;
      case P2P_TYPES.HELLO_ACK:
      case P2P_TYPES.HELLO:
        wsStatus = 'connected';
        state.partnerName = env.senderName || state.partnerName;
        if (data.statusText) state.partnerStatus = data.statusText;
        if (data.startDateEpochDay) state.startDateEpochDay = Math.min(state.startDateEpochDay, data.startDateEpochDay);
        if (data.isPremium) state.isPremium = true;
        save();
        showToast(`Paired with ${state.partnerName}!`, 'Live WebSocket sync with Android active');
        sendEnv(P2P_TYPES.FULL_SYNC, buildFullSyncPayload());
        render();
        break;
      case P2P_TYPES.COUPLE_META:
        if (data.startDateEpochDay) state.startDateEpochDay = data.startDateEpochDay;
        if (data.statusText != null) state.partnerStatus = data.statusText;
        if (data.partnerName) state.partnerName = data.partnerName;
        if (data.streakCount != null) state.streakCount = Math.max(state.streakCount, data.streakCount);
        if (data.isPremium) state.isPremium = true;
        if (data.sharedPhotoBase64 != null) state.sharedPhotoBase64 = data.sharedPhotoBase64;
        if (data.sharedPhotoUrl != null) state.sharedPhotoUrl = data.sharedPhotoUrl;
        if (data.activeGameInvite != null) {
          state.activeGameInvite = data.activeGameInvite;
          if (data.activeGameInvite) showToast('Game Invite!', `${state.partnerName} invited you to ${data.activeGameInvite}`);
        }
        if (data.winsTtt != null) state.winsTttPartner = data.winsTtt;
        if (data.winsC4 != null) state.winsC4Partner = data.winsC4;
        if (data.winsDg != null) state.winsDgPartner = data.winsDg;
        save();
        render();
        break;
      case P2P_TYPES.TODO_UPSERT: {
        const idx = state.todos.findIndex((t) => t.id === data.id);
        if (idx === -1) state.todos.unshift(data);
        else if (data.updatedAt >= state.todos[idx].updatedAt) state.todos[idx] = data;
        save();
        render();
        break;
      }
      case P2P_TYPES.PING:
        state.pings.unshift(data);
        state.pings = state.pings.slice(0, 20);
        save();
        showToast(`${data.fromName} sent a ${data.type.toLowerCase()}!`, 'Just now from Android');
        render();
        break;
      case P2P_TYPES.THUMB_HOLD:
        state.partnerHoldTimestamp = data.holdTimestamp || 0;
        if (state.partnerHoldTimestamp > 0 && thumbHolding) {
          triggerThumbMatch();
        }
        render();
        break;
      case P2P_TYPES.DAILY_ANSWER: {
        const existing = state.dailyAnswers[data.id] || {};
        const myAns = existing.myAnswer || '';
        const both = Boolean(myAns && data.senderAnswer);
        const merged = {
          id: data.id, questionId: data.questionId, deckId: data.deckId, deckTitle: data.deckTitle,
          prompt: data.prompt, format: data.format, optionA: data.optionA || '', optionB: data.optionB || '',
          dateKey: data.dateKey, myAnswer: myAns, partnerAnswer: data.senderAnswer,
          myAnsweredAt: existing.myAnsweredAt || 0, partnerAnsweredAt: data.senderAnsweredAt || Date.now(),
          isRevealed: both, updatedAt: Math.max(existing.updatedAt || 0, data.updatedAt || 0)
        };
        const wasRevealed = existing.isRevealed;
        state.dailyAnswers[data.id] = merged;
        if (both && !wasRevealed) onQuestionRevealed(merged);
        else if (!both) showToast(`${env.senderName} answered!`, 'Reply to unlock both answers');
        save();
        render();
        break;
      }
      case P2P_TYPES.INBOX_THREAD: {
        const t = {
          id: data.id, type: data.type, title: data.title, prompt: data.prompt,
          myAnswer: data.receiverAnswer || '', partnerAnswer: data.senderAnswer || '',
          createdAt: data.createdAt, updatedAt: data.updatedAt
        };
        const i = state.threads.findIndex((x) => x.id === t.id);
        if (i === -1) state.threads.unshift(t); else state.threads[i] = t;
        if (t.type === 'THINKING_OF_YOU') showToast('Thinking of you', `${env.senderName} held the Thumb Touch pad`);
        save();
        render();
        break;
      }
      case P2P_TYPES.INBOX_REPLY:
        if (!state.replies.some((r) => r.id === data.id)) {
          state.replies.push(data);
          save();
          if (activeThreadId === data.threadId && activeThreadRefresh) {
            activeThreadRefresh();
          } else {
            showToast(`Message from ${data.senderName || state.partnerName}`, data.body || '');
          }
          render();
        }
        break;
      case P2P_TYPES.DRAWING:
        state.latestDrawing = {
          id: data.id,
          strokes: JSON.parse(data.strokesJson || '[]'),
          senderDeviceId: data.senderDeviceId,
          senderName: data.senderName,
          caption: data.caption || 'Shared doodle',
          updatedAt: data.updatedAt
        };
        save();
        showToast(`New doodle from ${data.senderName}`, 'Updated live on your Home Board');
        render();
        break;
      case P2P_TYPES.DATE_IDEA_UPDATE:
        state.dateMeta[data.id] = {
          isSavedToBucket: data.isSavedToBucket,
          bucketStatus: data.bucketStatus,
          targetDate: data.targetDate || '',
          updatedAt: data.updatedAt
        };
        save();
        render();
        break;
      case P2P_TYPES.GAME_STATE: {
        const parsed = JSON.parse(data.stateJson || '{}');
        if (data.id === 'TTT') state.ttt = parsed;
        if (data.id === 'C4') state.c4 = parsed;
        if (data.id === 'DG') state.dg = parsed;
        if (data.id === 'TOD') state.tod = parsed;
        if (data.id === 'RP') state.rp = parsed;
        if (data.id === 'DICE') state.dice = parsed;
        if (data.id === 'ROULETTE') state.roulette = parsed;
        save();
        render();
        break;
      }
      case P2P_TYPES.FULL_SYNC: {
        if (data.meta) {
          if (data.meta.partnerName) state.partnerName = data.meta.partnerName;
          if (data.meta.statusText) state.partnerStatus = data.meta.statusText;
          if (data.meta.startDateEpochDay) state.startDateEpochDay = Math.min(state.startDateEpochDay, data.meta.startDateEpochDay);
          if (data.meta.streakCount) state.streakCount = Math.max(state.streakCount, data.meta.streakCount);
          if (data.meta.isPremium) state.isPremium = true;
          if (data.meta.sharedPhotoBase64 && !state.sharedPhotoBase64) state.sharedPhotoBase64 = data.meta.sharedPhotoBase64;
          if (data.meta.sharedPhotoUrl && !state.sharedPhotoUrl) state.sharedPhotoUrl = data.meta.sharedPhotoUrl;
          if (data.meta.winsTtt != null) state.winsTttPartner = Math.max(state.winsTttPartner, data.meta.winsTtt);
          if (data.meta.winsC4 != null) state.winsC4Partner = Math.max(state.winsC4Partner, data.meta.winsC4);
          if (data.meta.winsDg != null) state.winsDgPartner = Math.max(state.winsDgPartner, data.meta.winsDg);
        }
        (data.todos || []).forEach((rt) => {
          const i = state.todos.findIndex((t) => t.id === rt.id);
          if (i === -1) state.todos.push(rt);
          else if (rt.updatedAt > state.todos[i].updatedAt) state.todos[i] = rt;
        });
        (data.dailyAnswers || []).forEach((ra) => {
          const loc = state.dailyAnswers[ra.id] || {};
          const myA = loc.myAnswer || '';
          state.dailyAnswers[ra.id] = {
            id: ra.id, questionId: ra.questionId, deckId: ra.deckId, deckTitle: ra.deckTitle,
            prompt: ra.prompt, format: ra.format, optionA: ra.optionA || '', optionB: ra.optionB || '',
            dateKey: ra.dateKey, myAnswer: myA, partnerAnswer: ra.senderAnswer || loc.partnerAnswer || '',
            myAnsweredAt: loc.myAnsweredAt || 0, partnerAnsweredAt: ra.senderAnsweredAt || 0,
            isRevealed: Boolean(myA && (ra.senderAnswer || loc.partnerAnswer)), updatedAt: Math.max(loc.updatedAt || 0, ra.updatedAt || 0)
          };
        });
        (data.threads || []).forEach((t) => {
          if (!state.threads.some((x) => x.id === t.id)) {
            state.threads.push({
              id: t.id, type: t.type, title: t.title, prompt: t.prompt,
              myAnswer: t.receiverAnswer || '', partnerAnswer: t.senderAnswer || '',
              createdAt: t.createdAt, updatedAt: t.updatedAt
            });
          }
        });
        (data.replies || []).forEach((r) => {
          if (!state.replies.some((x) => x.id === r.id)) state.replies.push(r);
        });
        if (data.latestDrawing && (!state.latestDrawing || data.latestDrawing.updatedAt > state.latestDrawing.updatedAt)) {
          state.latestDrawing = {
            id: data.latestDrawing.id,
            strokes: JSON.parse(data.latestDrawing.strokesJson || '[]'),
            senderDeviceId: data.latestDrawing.senderDeviceId,
            senderName: data.latestDrawing.senderName,
            caption: data.latestDrawing.caption,
            updatedAt: data.latestDrawing.updatedAt
          };
        }
        (data.dateIdeas || []).forEach((d) => {
          const cur = state.dateMeta[d.id];
          if (!cur || d.updatedAt > cur.updatedAt) {
            state.dateMeta[d.id] = { isSavedToBucket: d.isSavedToBucket, bucketStatus: d.bucketStatus, targetDate: d.targetDate || '', updatedAt: d.updatedAt };
          }
        });
        (data.games || []).forEach((g) => {
          const parsed = JSON.parse(g.stateJson || '{}');
          if (g.id === 'TTT' && parsed.board) state.ttt = parsed;
          if (g.id === 'C4' && parsed.board) state.c4 = parsed;
          if (g.id === 'DG' && parsed.word) state.dg = parsed;
          if (g.id === 'TOD' && parsed.heatLevel) state.tod = parsed;
          if (g.id === 'RP' && parsed.scenarioId) state.rp = parsed;
          if (g.id === 'DICE' && parsed.heatLevel) state.dice = parsed;
          if (g.id === 'ROULETTE' && parsed.heatLevel) state.roulette = parsed;
        });
        save();
        render();
        break;
      }
    }
  }

  function triggerThumbMatch() {
    thumbMatchPulse = true;
    playWarmChime();
    showToast('Simultaneous Touch!', 'Connected warmth across both devices');
    setTimeout(() => { thumbMatchPulse = false; render(); }, 2400);
    render();
  }

  function onQuestionRevealed(ans) {
    const today = todayEpochDay();
    if (state.lastStreakDateEpochDay < today) state.streakCount += 1;
    state.lastStreakDateEpochDay = today;
    state.gemBalance += 10;
    const thread = {
      id: `thread_${ans.id}`, type: 'QUESTION', title: ans.deckTitle, prompt: ans.prompt,
      myAnswer: ans.myAnswer, partnerAnswer: ans.partnerAnswer, createdAt: Date.now(), updatedAt: Date.now()
    };
    const i = state.threads.findIndex((t) => t.id === thread.id);
    if (i === -1) state.threads.unshift(thread); else state.threads[i] = thread;
    sendEnv(P2P_TYPES.INBOX_THREAD, {
      id: thread.id, type: thread.type, title: thread.title, prompt: thread.prompt,
      senderAnswer: thread.myAnswer, receiverAnswer: thread.partnerAnswer,
      createdAt: thread.createdAt, updatedAt: thread.updatedAt
    });
    sendEnv(P2P_TYPES.COUPLE_META, { streakCount: state.streakCount, lastStreakDateEpochDay: today, updatedAt: Date.now() });
    showToast('Answers Revealed! +10 Gems', `Streak is now ${state.streakCount} days`);
  }

  // ---------- Canvas Helpers ----------
  function drawStrokesOnCanvas(canvas, strokes) {
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;
    const w = Math.max(1, Math.floor(rect.width * dpr));
    const h = Math.max(1, Math.floor(rect.height * dpr));
    if (canvas.width !== w || canvas.height !== h) { canvas.width = w; canvas.height = h; }
    const ctx = canvas.getContext('2d');
    ctx.clearRect(0, 0, w, h);
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    (strokes || []).forEach((s) => {
      if (!s.points || s.points.length === 0) return;
      // Convert Android ARGB Long or CSS hex
      let col = '#C85A6B';
      if (typeof s.colorHex === 'string') col = s.colorHex;
      else if (typeof s.colorHex === 'number') col = '#' + (s.colorHex & 0xFFFFFF).toString(16).padStart(6, '0');
      ctx.strokeStyle = col;
      ctx.fillStyle = col;
      const lw = Math.max(2, (s.strokeWidth || 8) * Math.min(w, h) / 260);
      ctx.lineWidth = lw;
      if (s.points.length === 1) {
        ctx.beginPath();
        ctx.arc(s.points[0].x * w, s.points[0].y * h, lw / 2, 0, Math.PI * 2);
        ctx.fill();
      } else {
        ctx.beginPath();
        ctx.moveTo(s.points[0].x * w, s.points[0].y * h);
        for (let i = 1; i < s.points.length; i++) ctx.lineTo(s.points[i].x * w, s.points[i].y * h);
        ctx.stroke();
      }
    });
  }

  function hexToArgbLong(hex) {
    return parseInt('FF' + hex.replace('#', ''), 16);
  }

  function openDrawingModal(initialStrokes, onSave) {
    const strokes = [...(initialStrokes || [])];
    let color = BRUSH_COLORS[0];
    let width = 10;
    let active = null;
    const modal = document.getElementById('modal-root');
    modal.classList.remove('hidden');
    modal.innerHTML = `
      <div class="modal-backdrop" id="m-bg">
        <div class="modal">
          <div class="row between">
            <h2>Shared Drawing Board</h2>
            <button class="btn btn-outline btn-sm" id="m-close">✕</button>
          </div>
          <p class="page-sub">Draw with mouse or finger — syncs directly to your partner's Home Board</p>
          <canvas id="draw-pad" class="draw-canvas mt-12"></canvas>
          <div class="row-wrap mt-12" id="swatches">
            ${BRUSH_COLORS.map((c) => `<button class="swatch ${c === color ? 'selected' : ''}" style="background:${c}" data-col="${c}"></button>`).join('')}
          </div>
          <div class="row mt-12">
            <span style="font-size:12px;color:var(--muted)">Brush</span>
            <input type="range" min="4" max="26" value="${width}" id="brush-size" class="grow" />
            <span id="brush-val" style="font-size:12px;font-weight:600">${width}px</span>
          </div>
          <input class="input mt-12" id="draw-caption" placeholder="Add a little note (optional)" />
          <div class="row mt-12">
            <button class="btn btn-outline" id="d-undo">Undo</button>
            <button class="btn btn-outline" id="d-clear">Clear</button>
            <button class="btn btn-primary grow" id="d-send">Send to Partner</button>
          </div>
        </div>
      </div>`;
    const canvas = document.getElementById('draw-pad');
    drawStrokesOnCanvas(canvas, strokes);

    const pos = (e) => {
      const r = canvas.getBoundingClientRect();
      return { x: Math.max(0, Math.min(1, (e.clientX - r.left) / r.width)), y: Math.max(0, Math.min(1, (e.clientY - r.top) / r.height)) };
    };
    canvas.onpointerdown = (e) => {
      canvas.setPointerCapture(e.pointerId);
      active = { colorHex: hexToArgbLong(color), strokeWidth: width, points: [pos(e)] };
      drawStrokesOnCanvas(canvas, [...strokes, active]);
    };
    canvas.onpointermove = (e) => {
      if (!active) return;
      active.points.push(pos(e));
      drawStrokesOnCanvas(canvas, [...strokes, active]);
    };
    canvas.onpointerup = () => {
      if (active) strokes.push(active);
      active = null;
      drawStrokesOnCanvas(canvas, strokes);
    };
    modal.querySelectorAll('[data-col]').forEach((b) => {
      b.onclick = () => {
        color = b.dataset.col;
        modal.querySelectorAll('.swatch').forEach((s) => s.classList.toggle('selected', s === b));
      };
    });
    document.getElementById('brush-size').oninput = (e) => {
      width = Number(e.target.value);
      document.getElementById('brush-val').textContent = `${width}px`;
    };
    document.getElementById('d-undo').onclick = () => { strokes.pop(); drawStrokesOnCanvas(canvas, strokes); };
    document.getElementById('d-clear').onclick = () => { strokes.length = 0; drawStrokesOnCanvas(canvas, strokes); };
    document.getElementById('m-close').onclick = () => modal.classList.add('hidden');
    document.getElementById('m-bg').onclick = (e) => { if (e.target.id === 'm-bg') modal.classList.add('hidden'); };
    document.getElementById('d-send').onclick = () => {
      if (strokes.length === 0) return;
      const cap = document.getElementById('draw-caption').value.trim();
      onSave(strokes, cap);
      modal.classList.add('hidden');
    };
  }

  function openDeckModal(deck) {
    const qs = QUESTIONS.filter((q) => q.deckId === deck.id);
    let idx = 0;
    const modal = document.getElementById('modal-root');
    modal.classList.remove('hidden');
    const draw = () => {
      const q = qs[idx];
      const id = `deck_${q.id}`;
      const existing = state.dailyAnswers[id];
      modal.innerHTML = `
        <div class="modal-backdrop" id="m-bg">
          <div class="modal">
            <div class="row between">
              <div><h2>${esc(deck.title)}</h2><div class="page-sub">Question ${idx + 1} of ${qs.length}</div></div>
              <button class="btn btn-outline btn-sm" id="m-close">✕</button>
            </div>
            <h3 class="mt-16" style="font-size:22px;line-height:1.3">${esc(q.prompt)}</h3>
            <div class="mt-16">
              ${existing && existing.myAnswer ? `
                <div class="answer-box"><div class="metric-label">Your Answer</div><div class="mt-8" style="font-weight:600">${esc(existing.myAnswer)}</div></div>
                <div class="answer-box">
                  <div class="metric-label">${esc(state.partnerName)}'s Answer ${existing.isRevealed ? '(Revealed!)' : '(Locked)'}</div>
                  <div class="mt-8 ${existing.isRevealed ? '' : 'blurred'}">${esc(existing.isRevealed ? existing.partnerAnswer : 'Secret until your partner replies')}</div>
                </div>` :
                (q.format === 'OPEN' ? `
                  <div class="row"><input class="input grow" id="deck-ans" placeholder="Write your honest answer…" /><button class="btn btn-primary" id="deck-sub">Lock In</button></div>` :
                  `<div class="bento-2">
                    <button class="btn btn-primary" id="deck-a">${esc(q.optionA)}</button>
                    <button class="btn btn-tonal" id="deck-b">${esc(q.optionB)}</button>
                  </div>`)}
            </div>
            <div class="row between mt-16">
              <button class="btn btn-outline" id="deck-prev" ${idx === 0 ? 'disabled' : ''}>Previous</button>
              <button class="btn btn-primary" id="deck-next">${idx < qs.length - 1 ? 'Next' : 'Done'}</button>
            </div>
          </div>
        </div>`;
      const submitDeck = (text) => { submitQuestionAnswer(id, q, deck.title, text); draw(); };
      if (document.getElementById('deck-a')) document.getElementById('deck-a').onclick = () => submitDeck(q.optionA);
      if (document.getElementById('deck-b')) document.getElementById('deck-b').onclick = () => submitDeck(q.optionB);
      if (document.getElementById('deck-sub')) document.getElementById('deck-sub').onclick = () => {
        const v = document.getElementById('deck-ans').value.trim();
        if (v) submitDeck(v);
      };
      document.getElementById('deck-prev').onclick = () => { if (idx > 0) { idx--; draw(); } };
      document.getElementById('deck-next').onclick = () => { if (idx < qs.length - 1) { idx++; draw(); } else modal.classList.add('hidden'); };
      document.getElementById('m-close').onclick = () => modal.classList.add('hidden');
      document.getElementById('m-bg').onclick = (e) => { if (e.target.id === 'm-bg') modal.classList.add('hidden'); };
    };
    draw();
  }

  function openThreadModal(thread) {
    const modal = document.getElementById('modal-root');
    modal.classList.remove('hidden');
    activeThreadId = thread.id;
    const closeModal = () => {
      activeThreadId = null;
      activeThreadRefresh = null;
      modal.classList.add('hidden');
    };
    const draw = () => {
      const liveThread = state.threads.find((t) => t.id === thread.id) || thread;
      const reps = state.replies.filter((r) => r.threadId === liveThread.id);
      modal.innerHTML = `
        <div class="modal-backdrop" id="m-bg">
          <div class="modal">
            <div class="row between">
              <div><h2>${esc(liveThread.title)}</h2><div class="page-sub">${esc(liveThread.prompt)}</div></div>
              <button class="btn btn-outline btn-sm" id="m-close">✕</button>
            </div>
            ${(liveThread.myAnswer || liveThread.partnerAnswer) ? `
              <div class="row-wrap mt-12">
                ${liveThread.myAnswer ? `<span class="badge sage">You: ${esc(liveThread.myAnswer)}</span>` : ''}
                ${liveThread.partnerAnswer ? `<span class="badge">${esc(state.partnerName)}: ${esc(liveThread.partnerAnswer)}</span>` : ''}
              </div>` : ''}
            <div class="mt-16" id="rep-scroll" style="display:flex;flex-direction:column;gap:8px;max-height:240px;overflow-y:auto">
              ${reps.length ? reps.map((r) => `
                <div style="align-self:${r.senderDeviceId === state.myDeviceId ? 'flex-end' : 'flex-start'};background:${r.senderDeviceId === state.myDeviceId ? 'var(--primary)' : 'var(--surface-tint)'};color:${r.senderDeviceId === state.myDeviceId ? '#fff' : 'var(--ink)'};padding:8px 13px;border-radius:14px;max-width:85%">
                  <div style="font-size:13px">${esc(r.body)}</div>
                </div>`).join('') : '<div class="page-sub">Start the conversation below</div>'}
            </div>
            <div class="row mt-16">
              <input class="input grow" id="rep-in" placeholder="Write a private reply…" />
              <button class="btn btn-primary" id="rep-send">Send</button>
            </div>
          </div>
        </div>`;
      const scrollEl = document.getElementById('rep-scroll');
      if (scrollEl) scrollEl.scrollTop = scrollEl.scrollHeight;
      const sendReply = () => {
        const inp = document.getElementById('rep-in');
        const body = (inp ? inp.value : '').trim();
        if (!body) return;
        const rep = { id: uid('rep'), threadId: liveThread.id, senderDeviceId: state.myDeviceId, senderName: state.myName, body, createdAt: Date.now() };
        state.replies.push(rep);
        save();
        sendEnv(P2P_TYPES.INBOX_REPLY, rep);
        draw();
        const nextInp = document.getElementById('rep-in');
        if (nextInp) nextInp.focus();
      };
      document.getElementById('rep-send').onclick = sendReply;
      const repIn = document.getElementById('rep-in');
      if (repIn) repIn.onkeydown = (e) => { if (e.key === 'Enter') sendReply(); };
      document.getElementById('m-close').onclick = closeModal;
      document.getElementById('m-bg').onclick = (e) => { if (e.target.id === 'm-bg') closeModal(); };
    };
    activeThreadRefresh = draw;
    draw();
  }

  function submitQuestionAnswer(id, q, deckTitle, myAnswer) {
    const clean = (myAnswer || '').trim();
    if (!clean) return;
    const now = Date.now();
    const existing = state.dailyAnswers[id] || {};
    const partnerAns = existing.partnerAnswer || '';
    const both = Boolean(partnerAns);
    const merged = {
      id, questionId: q.id, deckId: q.deckId, deckTitle, prompt: q.prompt,
      format: q.format, optionA: q.optionA || '', optionB: q.optionB || '',
      dateKey: epochToKey(todayEpochDay()), myAnswer: clean, partnerAnswer: partnerAns,
      myAnsweredAt: now, partnerAnsweredAt: existing.partnerAnsweredAt || 0,
      isRevealed: both, updatedAt: now
    };
    state.dailyAnswers[id] = merged;
    sendEnv(P2P_TYPES.DAILY_ANSWER, {
      id, questionId: q.id, deckId: q.deckId, deckTitle, prompt: q.prompt,
      format: q.format, optionA: q.optionA || '', optionB: q.optionB || '',
      dateKey: merged.dateKey, senderAnswer: clean, senderAnsweredAt: now, updatedAt: now
    });
    if (both && !existing.isRevealed) onQuestionRevealed(merged);
    else showToast('Answer locked in!', 'Stays blurred until partner answers too');
    save();
    render();
  }

  // ---------- Game Logic ----------
  function checkTtt(b) {
    const lines = [[0,1,2],[3,4,5],[6,7,8],[0,3,6],[1,4,7],[2,5,8],[0,4,8],[2,4,6]];
    for (const l of lines) { if (b[l[0]] && b[l[0]] === b[l[1]] && b[l[0]] === b[l[2]]) return [b[l[0]], l]; }
    return b.every(Boolean) ? ['DRAW', []] : ['', []];
  }
  function checkC4(b, rows, cols) {
    const dirs = [[0,1],[1,0],[1,1],[1,-1]];
    for (let r = 0; r < rows; r++) for (let c = 0; c < cols; c++) {
      const col = b[r * cols + c]; if (!col) continue;
      for (const [dr, dc] of dirs) {
        const line = []; let ok = true;
        for (let s = 0; s < 4; s++) {
          const nr = r + dr * s, nc = c + dc * s;
          if (nr < 0 || nr >= rows || nc < 0 || nc >= cols || b[nr * cols + nc] !== col) { ok = false; break; }
          line.push(nr * cols + nc);
        }
        if (ok) return [col, line];
      }
    }
    return b.every(Boolean) ? ['DRAW', []] : ['', []];
  }

  function presencePillHtml() {
    const live = wsStatus === 'connected';
    const cls = live ? 'online' : (wsStatus === 'connecting' ? 'connecting' : '');
    const label = live ? `${esc(state.partnerName)} · Live P2P` :
      wsStatus === 'connecting' ? (reconnectAttempt > 0 ? 'Reconnecting…' : 'Connecting…') : 'Local Mode';
    return `<div class="presence-pill ${cls}"><span class="dot"></span>${label}</div>`;
  }

  // ---------- Views ----------
  function renderHome() {
    const activeTodos = state.todos.filter((t) => !t.isDeleted);
    const photoSrc = state.sharedPhotoBase64 ? `data:image/jpeg;base64,${state.sharedPhotoBase64}` : (state.sharedPhotoUrl || '');
    const live = isLiveConnected();

    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Lovora</h1>
          <div class="page-sub">${esc(state.myName)} & ${esc(state.partnerName)}</div>
        </div>
        ${presencePillHtml()}
      </div>

      <div class="bento">
        <div class="card blush row between">
          <div>
            <div style="font-weight:700;font-size:14px">${live ? `${esc(state.partnerName)}'s status` : 'Connect via Direct P2P'}</div>
            <div class="page-sub">${live ? esc(state.partnerStatus) : (state.pairingCode.length === 6 ? `Ready with room code ${esc(state.pairingCode)} — tap Connect` : 'Open your partner\'s invite link with ?code= to sync live')}</div>
          </div>
          ${!live ? `<button class="btn btn-tonal btn-sm" id="go-pair">${state.pairingCode.length === 6 ? 'Connect' : 'Pair Now'}</button>` : ''}
        </div>

        <div class="bento-2">
          <div class="card gold">
            <div class="metric-label">🔥 Day Streak</div>
            <div class="metric-value">${state.streakCount}</div>
            ${state.missedStreakCount > 0 ? `<button class="btn btn-outline btn-sm" id="restore-streak">Restore ${state.missedStreakCount}d (-20 gems)</button>` : `<div class="metric-sub">Keep answering daily</div>`}
          </div>
          <div class="card rose">
            <div class="metric-label">◆ Gem Balance</div>
            <div class="metric-value">${state.gemBalance}</div>
            <div class="metric-sub">+10 free gems daily</div>
          </div>
        </div>

        <div class="card" style="padding:12px">
          <div class="photo-wrap">
            ${photoSrc ? `<img src="${esc(photoSrc)}" alt="Shared photo" />` : `<div style="text-align:center;color:var(--muted);padding:20px"><div style="font-size:36px">☕</div><div style="font-size:13px;margin-top:6px">Add a shared photo for both devices</div></div>`}
            <div class="photo-actions">
              <label class="btn btn-tonal btn-sm" style="cursor:pointer">Upload<input type="file" accept="image/*" id="photo-file" hidden /></label>
              <button class="btn btn-outline btn-sm" id="photo-url-btn">URL</button>
            </div>
          </div>
        </div>

        <div class="bento bento-desktop-2">
          <div class="card">
            <h3>Quick Affection Pings</h3>
            <div class="page-sub">${state.pings.length ? `Latest: ${esc(state.pings[0].fromName)} sent a ${state.pings[0].type.toLowerCase()}` : 'Send a real-time pulse to your partner'}</div>
            <div class="row mt-12">
              <button class="btn btn-tonal grow" data-ping="HUG">🤗 Hug</button>
              <button class="btn btn-tonal grow" data-ping="KISS">💋 Kiss</button>
              <button class="btn btn-tonal grow" data-ping="WINK">😉 Wink</button>
            </div>
          </div>

          <div class="card row ${thumbMatchPulse ? 'gold' : (thumbHolding ? 'rose' : '')}">
            <button class="thumb-pad ${thumbMatchPulse ? 'match' : (thumbHolding ? 'holding' : '')}" id="thumb-btn" title="Press and hold">♥</button>
            <div class="grow">
              <h3>Thumb Touch</h3>
              <div class="page-sub mt-8">${thumbMatchPulse ? 'Synced together right now!' : (thumbHolding ? 'Holding… keep pressing' : 'Hold together for chime & glow. Solo hold sends a Thinking of you card.')}</div>
            </div>
          </div>
        </div>

        <div class="card" id="open-draw-card" style="cursor:pointer">
          <div class="row between">
            <div>
              <h3>Shared Drawing Board</h3>
              <div class="page-sub">${state.latestDrawing ? `By ${esc(state.latestDrawing.senderName)} · ${esc(state.latestDrawing.caption)}` : 'Click to sketch a note together'}</div>
            </div>
            <button class="btn btn-tonal btn-sm" id="open-draw-btn">Draw</button>
          </div>
          <canvas id="home-draw-preview" class="canvas-preview mt-12"></canvas>
        </div>

        <div class="card">
          <h3>Shared To-Do List</h3>
          <div class="row mt-12">
            <input class="input grow" id="todo-in" placeholder="Add a shared plan or errand…" />
            <button class="btn btn-primary" id="todo-add">Add</button>
          </div>
          <div class="mt-12">
            ${activeTodos.length ? activeTodos.map((t) => `
              <div class="todo-item">
                <button class="btn btn-outline btn-sm" data-todo-toggle="${esc(t.id)}">${t.isCompleted ? '✓' : '○'}</button>
                <span class="grow ${t.isCompleted ? 'todo-done' : ''}">${esc(t.title)}</span>
                <button class="btn btn-outline btn-sm" data-todo-del="${esc(t.id)}">✕</button>
              </div>`).join('') : '<div class="page-sub">No shared tasks yet.</div>'}
          </div>
        </div>
      </div>`;
  }

  function renderInbox() {
    const todayKey = epochToKey(todayEpochDay());
    const daily = state.dailyAnswers[`daily_${todayKey}`] || Object.values(state.dailyAnswers)[0];
    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Questions & Inbox</h1>
          <div class="page-sub">Blind-answer reveal: locked until both partners reply</div>
        </div>
        ${presencePillHtml()}
      </div>
      <div class="seg-bar">
        <button class="seg-btn ${state.inboxSeg === 'questions' ? 'active' : ''}" data-iseg="questions">Daily & Decks</button>
        <button class="seg-btn ${state.inboxSeg === 'inbox' ? 'active' : ''}" data-iseg="inbox">Inbox (${state.threads.length})</button>
      </div>
      ${state.inboxSeg === 'questions' ? `
        ${daily ? `
          <div class="card rose">
            <div class="row between"><span class="badge" style="background:var(--primary);color:#fff">TODAY · ${esc(daily.deckTitle)}</span><span>${daily.isRevealed ? '🔓' : '🔒'}</span></div>
            <h2 class="mt-12" style="font-size:24px">${esc(daily.prompt)}</h2>
            <div class="mt-12">
              ${daily.myAnswer ? `
                <div class="answer-box"><div class="metric-label">Your Answer</div><div class="mt-8">${esc(daily.myAnswer)}</div></div>
                <div class="answer-box"><div class="metric-label">${esc(state.partnerName)} ${daily.isRevealed ? '(Revealed!)' : '(Locked)'}</div>
                <div class="mt-8 ${daily.isRevealed ? '' : 'blurred'}">${esc(daily.isRevealed ? daily.partnerAnswer : 'Secret until your partner answers')}</div></div>
              ` : (daily.format === 'OPEN' ? `
                <div class="row"><input class="input grow" id="daily-in" placeholder="Write your honest answer…" /><button class="btn btn-primary" id="daily-sub">Send</button></div>
              ` : `
                <div class="bento-2">
                  <button class="btn btn-primary" id="daily-a">${esc(daily.optionA)}</button>
                  <button class="btn btn-tonal" id="daily-b">${esc(daily.optionB)}</button>
                </div>`)}
            </div>
          </div>` : ''}
        <h2 class="mt-16" style="margin-bottom:10px">Question Decks</h2>
        <div class="bento bento-desktop-2">
          ${DECKS.map((d) => {
            const locked = d.isPremium && !state.isPremium;
            return `<div class="card ${locked ? 'blush' : ''}" data-deck="${d.id}" style="cursor:pointer">
              <div class="row between"><h3>${esc(d.title)}</h3><span class="badge ${locked ? 'gold' : 'sage'}">${locked ? '🔒 20 gems' : '10 Qs'}</span></div>
              <div class="page-sub mt-8">${esc(d.subtitle)}</div>
            </div>`;
          }).join('')}
        </div>
      ` : `
        <div class="bento">
          ${state.threads.length ? state.threads.map((t) => {
            const count = state.replies.filter((r) => r.threadId === t.id).length;
            return `<div class="card" data-thread="${esc(t.id)}" style="cursor:pointer">
              <div class="row between"><span class="badge ${t.type === 'THINKING_OF_YOU' ? '' : 'sage'}">${esc(t.title)}</span><span class="page-sub">${count} replies</span></div>
              <h3 class="mt-8">${esc(t.prompt)}</h3>
            </div>`;
          }).join('') : '<div class="card blush"><div class="page-sub">Your Private Inbox is quiet. Revealed questions and Thinking of you cards appear here.</div></div>'}
        </div>
      `}`;
  }

  function drawRouletteWheel(canvas, segments, angleDeg) {
    if (!canvas) return;
    const dpr = window.devicePixelRatio || 1;
    const size = 210;
    canvas.width = size * dpr;
    canvas.height = size * dpr;
    canvas.style.width = size + 'px';
    canvas.style.height = size + 'px';
    const ctx = canvas.getContext('2d');
    ctx.scale(dpr, dpr);
    ctx.clearRect(0, 0, size, size);
    const r = size / 2 - 4;
    const cx = size / 2, cy = size / 2;
    const colors = ['#F7D9DE', '#F6E7C8', '#DAE8E2', '#EBA8B3'];
    const step = (Math.PI * 2) / Math.max(1, segments.length);
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate((angleDeg * Math.PI) / 180);
    segments.forEach((lbl, i) => {
      const a0 = -Math.PI / 2 + i * step;
      const a1 = a0 + step;
      ctx.beginPath();
      ctx.moveTo(0, 0);
      ctx.arc(0, 0, r, a0, a1);
      ctx.closePath();
      ctx.fillStyle = colors[i % colors.length];
      ctx.fill();
      ctx.lineWidth = 2;
      ctx.strokeStyle = '#FFFFFF';
      ctx.stroke();
    });
    ctx.beginPath(); ctx.arc(0, 0, 18, 0, Math.PI * 2); ctx.fillStyle = '#C85A6B'; ctx.fill();
    ctx.beginPath(); ctx.arc(0, 0, 9, 0, Math.PI * 2); ctx.fillStyle = '#FFFFFF'; ctx.fill();
    ctx.restore();
  }

  function heatRowHtml(selected, prefix) {
    return `<div class="row" style="gap:8px;margin-top:10px">
      ${[['SWEET','✨ Sweet'],['FLIRTY','♥ Flirty'],['SPICY','🔥 Spicy']].map(([k,l]) => `<button class="chip grow ${selected === k ? 'active' : ''}" data-${prefix}heat="${k}" style="justify-content:center">${l}</button>`).join('')}
    </div>`;
  }

  function renderGames() {
    const me = state.winsTttMe + state.winsC4Me + state.winsDgMe;
    const pt = state.winsTttPartner + state.winsC4Partner + state.winsDgPartner;
    const gamesList = [
      ['TOD', '🔥 Truth or Dare'],
      ['RP', '🎭 Roleplays'],
      ['DICE', '🎲 Desire Dice'],
      ['ROULETTE', '🎡 Roulette'],
      ['DG', '🎨 Draw & Guess'],
      ['TTT', '✖ Tic Tac Toe'],
      ['C4', '🟡 Connect 4']
    ];
    const tod = state.tod || { heatLevel: 'FLIRTY', activeType: '', currentPrompt: '', turnName: '', completedCount: 0, history: [], customPrompts: [] };
    const rp = state.rp || { category: 'ALL', ...ROLEPLAYS[0], scenarioId: ROLEPLAYS[0].id, activeTwist: '', swappedRoles: false, messages: [] };
    const dice = state.dice || { heatLevel: 'FLIRTY', action: 'Whisper', target: 'Ear', duration: '15 seconds', rolledBy: '', rollCount: 0, history: [] };
    const rl = state.roulette || { heatLevel: 'FLIRTY', selectedIndex: -1, rotationDegrees: 0, lastResult: '', spunBy: '', completed: false, spinCount: 0 };
    const myRole = !rp.swappedRoles ? rp.roleA : rp.roleB;
    const partnerRole = !rp.swappedRoles ? rp.roleB : rp.roleA;
    const filteredRp = rp.category === 'ALL' ? ROLEPLAYS : ROLEPLAYS.filter((s) => s.category === rp.category);
    const rlSegs = ROULETTE_SEGMENTS[rl.heatLevel] || ROULETTE_SEGMENTS.FLIRTY;

    return `
      <div class="page-header">
        <div>
          <h1 class="page-title">Games Arcade</h1>
          <div class="page-sub">7 playful & spicy 2-player games synced live</div>
        </div>
        ${presencePillHtml()}
      </div>
      ${state.activeGameInvite ? `<div class="card rose row between" style="margin-bottom:12px"><div><strong>Active invite:</strong> ${esc(state.activeGameInvite)}</div><button class="btn btn-outline btn-sm" id="clear-invite">✕</button></div>` : ''}
      <div class="card gold row between" style="text-align:center;margin-bottom:14px">
        <div class="grow"><div class="metric-label">${esc(state.myName)}</div><div class="serif" style="font-size:28px">${me}</div><div class="page-sub">arcade wins</div></div>
        <div style="text-align:center"><div style="font-size:26px">🏆</div><div class="badge" style="margin-top:2px">${tod.completedCount || 0} dares</div></div>
        <div class="grow"><div class="metric-label">${esc(state.partnerName)}</div><div class="serif" style="font-size:28px">${pt}</div><div class="page-sub">arcade wins</div></div>
      </div>
      <div class="chips" style="margin-bottom:12px;overflow-x:auto;flex-wrap:nowrap;padding-bottom:4px">
        ${gamesList.map(([id, label]) => `<button class="chip ${state.gameSeg === id ? 'active' : ''}" data-gseg="${id}" style="white-space:nowrap">${label}</button>`).join('')}
      </div>

      ${state.gameSeg === 'TOD' ? `
        <div class="card">
          <div class="row between">
            <div><h3>Truth or Dare</h3><div class="page-sub">${tod.completedCount || 0} completed · ${esc(tod.heatLevel)} deck</div></div>
            <button class="btn btn-outline btn-sm" id="inv-tod">Invite</button>
          </div>
          ${heatRowHtml(tod.heatLevel, 'tod')}
          <div class="card blush mt-12" style="text-align:center;padding:22px 16px">
            ${tod.currentPrompt ? `
              <span class="badge">${esc(tod.activeType)} · ${esc(tod.heatLevel)}</span>
              <h3 class="mt-12">${esc(tod.currentPrompt)}</h3>
              ${tod.turnName ? `<div class="page-sub mt-8">Drawn by ${esc(tod.turnName)}</div>` : ''}
            ` : `
              <div style="font-size:28px">🔥</div>
              <h3 class="mt-8">${tod.turnName ? `Next up: ${esc(tod.turnName)}` : 'Pick Truth, Dare, or Mix!'}</h3>
              <div class="page-sub">Cards sync live to Android</div>
            `}
          </div>
          <div class="row mt-12" style="gap:8px">
            <button class="btn btn-tonal grow" id="tod-truth">Truth</button>
            <button class="btn btn-primary grow" id="tod-dare">Dare</button>
            <button class="btn btn-outline" id="tod-mix">Mix</button>
          </div>
          ${tod.currentPrompt ? `<div class="row mt-8" style="gap:8px"><button class="btn btn-sage grow" id="tod-done">Done!</button><button class="btn btn-outline" id="tod-skip">Skip</button></div>` : ''}
          <div class="row mt-12" style="gap:8px">
            <select id="tod-cust-type" class="input" style="width:96px"><option value="DARE">Dare</option><option value="TRUTH">Truth</option></select>
            <input id="tod-cust-in" class="input grow" placeholder="Write a custom card…" />
            <button class="btn btn-tonal" id="tod-cust-add">Add</button>
          </div>
          ${(tod.history || []).length ? `<div class="mt-12" style="display:flex;flex-direction:column;gap:6px">${(tod.history || []).slice(-4).reverse().map((h) => `<div class="answer-box" style="margin:0;padding:8px 11px"><div class="metric-label">${esc(h.type)} · ${esc(h.heatLevel)} · ${esc(h.completedBy)} (${esc((h.status || '').toLowerCase())})</div><div>${esc(h.prompt)}</div></div>`).join('')}</div>` : ''}
        </div>
      ` : state.gameSeg === 'RP' ? `
        <div class="card">
          <div class="row between">
            <div><h3>Roleplay Studio</h3><div class="page-sub">Pick a scene, swap roles, chat live</div></div>
            <button class="btn btn-outline btn-sm" id="inv-rp">Invite</button>
          </div>
          <div class="chips mt-8">
            ${[['ALL','All'],['ROMANTIC','Romantic'],['PLAYFUL','Playful'],['SPICY','Flirty & Spicy']].map(([k,l]) => `<button class="chip ${rp.category === k ? 'active' : ''}" data-rpcat="${k}">${l}</button>`).join('')}
          </div>
          <div class="chips mt-8" style="overflow-x:auto;flex-wrap:nowrap;padding-bottom:4px">
            ${filteredRp.map((s) => `<button class="chip ${rp.scenarioId === s.id ? 'active' : ''}" data-rpid="${s.id}" style="white-space:nowrap">${esc(s.title)}</button>`).join('')}
          </div>
          <div class="card gold mt-12">
            <div class="row between"><h3>🎭 ${esc(rp.title)}</h3><span class="badge">${esc(rp.vibe)}</span></div>
            <p class="page-sub mt-8">${esc(rp.setting)}</p>
            <div class="row mt-8" style="gap:8px">
              <div class="answer-box grow" style="margin:0"><div class="metric-label">YOU</div><strong>${esc(myRole)}</strong></div>
              <div class="answer-box grow" style="margin:0"><div class="metric-label">${esc(state.partnerName).toUpperCase()}</div><strong>${esc(partnerRole)}</strong></div>
            </div>
            <div class="mt-8" style="font-style:italic;font-size:13.5px">"${esc(rp.opener)}"</div>
            ${rp.activeTwist ? `<div class="card rose mt-8" style="padding:10px"><strong>${esc(rp.activeTwist)}</strong></div>` : ''}
            <div class="row mt-12" style="gap:8px">
              <button class="btn btn-outline grow" id="rp-swap">Swap Roles</button>
              <button class="btn btn-tonal grow" id="rp-twist">✨ Plot Twist</button>
            </div>
          </div>
          <div class="mt-12" style="display:flex;flex-direction:column;gap:6px">
            ${(rp.messages || []).length ? (rp.messages || []).slice(-8).map((m) => `<div class="answer-box" style="margin:0;padding:8px 11px;background:${m.senderName === state.myName ? 'var(--primary-soft)' : 'var(--sage-soft)'}"><div class="metric-label">${esc(m.roleLabel)} · ${esc(m.senderName)}</div><div>${esc(m.text)}</div></div>`).join('') : '<div class="page-sub">Deliver the opening line or improvise below!</div>'}
          </div>
          <div class="row mt-12" style="gap:8px"><input class="input grow" id="rp-in" placeholder="Say something as ${esc(myRole)}…" /><button class="btn btn-primary" id="rp-send">Send</button></div>
        </div>
      ` : state.gameSeg === 'DICE' ? `
        <div class="card">
          <div class="row between">
            <div><h3>Desire Dice</h3><div class="page-sub">${dice.rolledBy ? `Rolled by ${esc(dice.rolledBy)} · Roll #${dice.rollCount}` : 'Roll 3 synced dice for playful dares'}</div></div>
            <button class="btn btn-outline btn-sm" id="inv-dice">Invite</button>
          </div>
          ${heatRowHtml(dice.heatLevel, 'dice')}
          <div class="row mt-12" style="gap:8px">
            <div class="card rose grow" style="text-align:center;padding:18px 8px"><div class="metric-label">ACTION</div><div style="font-weight:700;margin-top:6px">${esc(dice.action)}</div></div>
            <div class="card sage grow" style="text-align:center;padding:18px 8px"><div class="metric-label">SPOT</div><div style="font-weight:700;margin-top:6px">${esc(dice.target)}</div></div>
            <div class="card gold grow" style="text-align:center;padding:18px 8px"><div class="metric-label">TIME</div><div style="font-weight:700;margin-top:6px">${esc(dice.duration)}</div></div>
          </div>
          <button class="btn btn-primary mt-12" id="dice-roll" style="width:100%">🎲 Roll Desire Dice</button>
          ${(dice.history || []).length ? `<div class="mt-12" style="display:flex;flex-direction:column;gap:6px">${(dice.history || []).slice().reverse().map((h) => `<div class="answer-box" style="margin:0;padding:8px 11px">${esc(h)}</div>`).join('')}</div>` : ''}
        </div>
      ` : state.gameSeg === 'ROULETTE' ? `
        <div class="card">
          <div class="row between">
            <div><h3>Love Roulette</h3><div class="page-sub">${rl.spunBy ? `Spun by ${esc(rl.spunBy)} · Spin #${rl.spinCount}` : 'Spin the wheel for a shared surprise'}</div></div>
            <button class="btn btn-outline btn-sm" id="inv-rl">Invite</button>
          </div>
          ${heatRowHtml(rl.heatLevel, 'rl')}
          <div style="position:relative;display:flex;justify-content:center;align-items:center;margin:16px 0">
            <div style="position:absolute;top:-6px;z-index:2;font-size:20px;color:var(--primary)">▼</div>
            <canvas id="rl-canvas" style="transition:transform 1.5s cubic-bezier(.17,.67,.25,1);transform:rotate(${rl.rotationDegrees || 0}deg)"></canvas>
          </div>
          ${rl.lastResult ? `<div class="card ${rl.completed ? 'sage' : 'rose'} row between" style="margin-bottom:10px"><div><div class="metric-label">${rl.completed ? 'COMPLETED!' : 'LANDED ON'}</div><strong>${esc(rl.lastResult)}</strong></div>${rl.completed ? '✓' : '<button class="btn btn-tonal btn-sm" id="rl-done">Done!</button>'}</div>` : ''}
          <button class="btn btn-primary" id="rl-spin" style="width:100%">✨ Spin the Wheel</button>
          <div class="page-sub mt-12">On this wheel: ${esc(rlSegs.join(' · '))}</div>
        </div>
      ` : state.gameSeg === 'TTT' ? `
        <div class="card">
          <div class="row between">
            <div><h3>Tic Tac Toe</h3><div class="page-sub">${state.ttt.winnerSymbol === 'DRAW' ? 'Friendly draw!' : state.ttt.winnerSymbol ? `${state.ttt.winnerSymbol} wins!` : `Turn: ${state.ttt.nextSymbol}`}</div></div>
            <div class="row"><button class="btn btn-outline btn-sm" id="inv-ttt">Invite</button><button class="btn btn-tonal btn-sm" id="ttt-reset">Rematch</button></div>
          </div>
          <div class="ttt-grid">
            ${state.ttt.board.map((c, i) => `<button class="ttt-cell ${c === 'O' ? 'o' : ''} ${(state.ttt.winningIndices || []).includes(i) ? 'win' : ''}" data-ttt="${i}">${esc(c)}</button>`).join('')}
          </div>
        </div>` : state.gameSeg === 'C4' ? `
        <div class="card">
          <div class="row between">
            <div><h3>Four in a Row</h3><div class="page-sub">${state.c4.winnerColor === 'DRAW' ? 'Draw!' : state.c4.winnerColor ? `${state.c4.winnerColor === 'R' ? 'Rose' : 'Gold'} wins!` : `Tap column · Next: ${state.c4.nextColor === 'R' ? 'Rose' : 'Gold'}`}</div></div>
            <div class="row"><button class="btn btn-outline btn-sm" id="inv-c4">Invite</button><button class="btn btn-tonal btn-sm" id="c4-reset">Reset</button></div>
          </div>
          <div class="c4-board">
            ${state.c4.board.map((tok, idx) => `<button class="c4-cell ${tok} ${(state.c4.winningIndices || []).includes(idx) ? 'win' : ''}" data-c4col="${idx % 7}"></button>`).join('')}
          </div>
        </div>` : `
        <div class="card">
          <div class="row between">
            <div><h3>Draw & Guess</h3><div class="page-sub">${state.dg.solvedBy ? `Solved by ${esc(state.dg.solvedBy)}! Word: ${esc(state.dg.word)}` : `Hint: ${esc(state.dg.hint)}`}</div></div>
            <button class="btn btn-tonal btn-sm" id="dg-next">New Word</button>
          </div>
          <div class="chips mt-8">
            ${[['COZY','Cozy'],['DATE','Date Night'],['SPICY','Flirty']].map(([k,l]) => `<button class="chip ${state.dgPack === k ? 'active' : ''}" data-dgpack="${k}">${l}</button>`).join('')}
          </div>
          <div class="row mt-8" style="gap:8px"><span class="badge gold">Secret word: ${esc(state.dg.word)}</span>${(state.dg.strokes || []).length ? '<button class="btn btn-outline btn-sm" id="dg-clear">Clear</button>' : ''}</div>
          <canvas id="dg-preview" class="canvas-preview mt-12" style="height:190px;cursor:pointer"></canvas>
          <button class="btn btn-tonal btn-sm mt-8" id="dg-draw-btn">Draw Clue</button>
          <div class="mt-12" style="display:flex;flex-direction:column;gap:6px">
            ${(state.dg.guesses || []).slice(-5).map((g) => `<div class="answer-box" style="margin:0;padding:7px 11px;background:${g.isCorrect ? 'var(--sage-soft)' : 'var(--surface-tint)'}"><strong>${esc(g.senderName)}:</strong> ${esc(g.text)} ${g.isCorrect ? '✓' : ''}</div>`).join('')}
          </div>
          <div class="row mt-12"><input class="input grow" id="dg-in" placeholder="Type your guess…" /><button class="btn btn-primary" id="dg-sub">Guess</button></div>
        </div>`}`;
  }

  function renderDates() {
    const cats = ['All', 'Outdoor', 'Cozy Night In', 'Foodie', 'Creative', 'Adventure', 'Long Distance', 'Budget', 'Spontaneous'];
    const merged = SEED_DATES.map((d) => ({ ...d, ...(state.dateMeta[d.id] || { isSavedToBucket: false, bucketStatus: 'NONE', targetDate: '' }) }));
    const savedCount = merged.filter((d) => d.isSavedToBucket).length;
    const list = state.dateSeg === 'bucket' ? merged.filter((d) => d.isSavedToBucket) :
      merged.filter((d) => (state.dateCat === 'All' || d.category === state.dateCat) && (state.dateEnergy === 'ALL' || d.energyLevel === state.dateEnergy) && (!state.dateLD || d.isLongDistance));
    return `
      <div class="page-header">
        <div><h1 class="page-title">Plans & Dates</h1><div class="page-sub">28 curated ideas across 8 categories</div></div>
        ${presencePillHtml()}
      </div>
      <div class="seg-bar">
        <button class="seg-btn ${state.dateSeg === 'explore' ? 'active' : ''}" data-dseg="explore">Explore (${SEED_DATES.length})</button>
        <button class="seg-btn ${state.dateSeg === 'bucket' ? 'active' : ''}" data-dseg="bucket">Bucket List (${savedCount})</button>
      </div>
      ${state.dateSeg === 'explore' ? `
        <div class="chips">${cats.map((c) => `<button class="chip ${state.dateCat === c ? 'active' : ''}" data-cat="${c}">${c}</button>`).join('')}</div>
        <div class="chips mt-8">
          ${[['ALL','Any Energy'],['LOW','Low'],['MEDIUM','Medium'],['HIGH','High']].map(([k,l]) => `<button class="chip ${state.dateEnergy === k ? 'active' : ''}" data-en="${k}">${l}</button>`).join('')}
          <button class="chip ${state.dateLD ? 'active' : ''}" id="toggle-ld">Long-Distance</button>
        </div>` : ''}
      <div class="bento bento-desktop-2 mt-12">
        ${list.length ? list.map((d) => `
          <div class="card">
            <div class="row-wrap"><span class="badge">${esc(d.category)}</span><span class="badge sage">${d.energyLevel}</span>${d.isLongDistance ? '<span class="badge gold">LD</span>' : ''}</div>
            <h3 class="mt-8">${esc(d.title)}</h3>
            <p class="page-sub">${esc(d.description)}</p>
            ${state.dateSeg === 'bucket' ? `
              <div class="row-wrap mt-12">
                <button class="btn btn-sm ${d.bucketStatus === 'PLANNED' ? 'btn-primary' : 'btn-outline'}" data-bstat="${d.id}:PLANNED">Planned</button>
                <button class="btn btn-sm ${d.bucketStatus === 'COMPLETED' ? 'btn-sage' : 'btn-outline'}" data-bstat="${d.id}:COMPLETED">Completed</button>
                <button class="btn btn-sm btn-outline" data-bdate="${d.id}">${d.targetDate ? esc(d.targetDate) : 'Set date'}</button>
              </div>` : `
              <button class="btn btn-sm mt-12 ${d.isSavedToBucket ? 'btn-tonal' : 'btn-primary'}" data-save-date="${d.id}">${d.isSavedToBucket ? '♥ Saved to Bucket List' : '+ Save to Bucket List'}</button>`}
          </div>`).join('') : '<div class="card blush"><div class="page-sub">No date ideas here yet.</div></div>'}
      </div>`;
  }

  function renderProfile() {
    return `
      <div class="page-header">
        <div><h1 class="page-title">Pair & Profile</h1><div class="page-sub">Direct peer-to-peer connection — no login required</div></div>
        ${presencePillHtml()}
      </div>
      <div class="bento">
        <div class="card ${wsStatus === 'connected' ? 'sage' : ''}">
          <h3>Connect to Android Host</h3>
          <div class="page-sub mt-8">Auto-connects when opened from your partner's live link, or paste the link/host URL and 6-character code below.</div>
          <div class="mt-12">
            <div class="metric-label">Invite Link or Host Address</div>
            <input class="input mt-8" id="host-in" value="${esc(state.hostAddress)}" placeholder="https://xxx.pinggy-free.link/?code=ABC123" />
          </div>
          <div class="mt-12">
            <div class="metric-label">6-Character Room Code</div>
            <input class="input mt-8" id="code-in" value="${esc(state.pairingCode)}" placeholder="ABC123" maxlength="6" style="text-transform:uppercase;letter-spacing:2px;font-weight:700" />
          </div>
          <div class="row mt-12" style="gap:8px">
            <button class="btn btn-primary grow" id="connect-btn">${wsStatus === 'connected' ? 'Reconnect' : 'Connect'}</button>
            ${wsStatus !== 'offline' ? '<button class="btn btn-outline" id="disconnect-btn">Disconnect</button>' : ''}
          </div>
        </div>
        <div class="card">
          <h3>Your Profile</h3>
          <div class="mt-12"><div class="metric-label">Your Name</div><input class="input mt-8" id="me-name" value="${esc(state.myName)}" /></div>
          <div class="mt-12"><div class="metric-label">Live Mood / Status</div><input class="input mt-8" id="me-status" value="${esc(state.myStatus)}" /></div>
          <div class="mt-12"><div class="metric-label">Partner Nickname</div><input class="input mt-8" id="pt-name" value="${esc(state.partnerName)}" /></div>
          <div class="row mt-12">
            <button class="btn btn-primary grow" id="save-profile">Save Profile</button>
            ${!state.isPremium ? '<button class="btn btn-tonal" id="unlock-plus">Unlock Plus (20)</button>' : '<span class="badge sage">Plus Active</span>'}
          </div>
        </div>
      </div>`;
  }

  function render() {
    document.querySelectorAll('[data-tab]').forEach((b) => {
      b.classList.toggle('active', b.dataset.tab === state.tab);
    });
    const root = document.getElementById('app-root');
    if (state.tab === 'home') root.innerHTML = renderHome();
    if (state.tab === 'inbox') root.innerHTML = renderInbox();
    if (state.tab === 'games') root.innerHTML = renderGames();
    if (state.tab === 'dates') root.innerHTML = renderDates();
    if (state.tab === 'profile') root.innerHTML = renderProfile();
    bindEvents();
  }

  function bindEvents() {
    const q = (id) => document.getElementById(id);

    if (state.tab === 'home') {
      if (q('go-pair')) q('go-pair').onclick = () => { state.tab = 'profile'; render(); };
      if (q('restore-streak')) q('restore-streak').onclick = () => {
        if (state.gemBalance >= 20 && state.missedStreakCount > 0) {
          state.streakCount = state.missedStreakCount; state.missedStreakCount = 0; state.gemBalance -= 20;
          save(); sendEnv(P2P_TYPES.COUPLE_META, { streakCount: state.streakCount, updatedAt: Date.now() });
          showToast('Streak Restored!', `${state.streakCount} days saved`); render();
        }
      };
      if (q('photo-file')) q('photo-file').onchange = (e) => {
        const file = e.target.files?.[0]; if (!file) return;
        const reader = new FileReader();
        reader.onload = () => {
          const img = new Image();
          img.onload = () => {
            const max = 720, scale = Math.min(max / img.width, max / img.height, 1);
            const c = document.createElement('canvas'); c.width = img.width * scale; c.height = img.height * scale;
            c.getContext('2d').drawImage(img, 0, 0, c.width, c.height);
            const b64 = c.toDataURL('image/jpeg', 0.72).split(',')[1];
            state.sharedPhotoBase64 = b64; state.sharedPhotoUrl = '';
            save(); sendEnv(P2P_TYPES.COUPLE_META, { sharedPhotoBase64: b64, sharedPhotoUrl: '', updatedAt: Date.now() });
            showToast('Shared Photo Updated', 'Synced directly to Android'); render();
          };
          img.src = reader.result;
        };
        reader.readAsDataURL(file);
      };
      if (q('photo-url-btn')) q('photo-url-btn').onclick = () => {
        const u = prompt('Paste image URL:', state.sharedPhotoUrl || '');
        if (u != null) {
          state.sharedPhotoUrl = u.trim(); state.sharedPhotoBase64 = '';
          save(); sendEnv(P2P_TYPES.COUPLE_META, { sharedPhotoUrl: state.sharedPhotoUrl, sharedPhotoBase64: '', updatedAt: Date.now() }); render();
        }
      };
      document.querySelectorAll('[data-ping]').forEach((b) => b.onclick = () => {
        const ping = { id: uid('ping'), type: b.dataset.ping, fromDeviceId: state.myDeviceId, fromName: state.myName, createdAt: Date.now() };
        state.pings.unshift(ping); state.pings = state.pings.slice(0, 20);
        save(); sendEnv(P2P_TYPES.PING, ping); showToast(`${ping.type} Sent!`, wsStatus === 'connected' ? 'Delivered live to Android' : 'Saved locally'); render();
      });
      if (q('thumb-btn')) {
        let heldAt = 0;
        const start = () => {
          thumbHolding = true; heldAt = Date.now();
          state.myHoldTimestamp = heldAt;
          sendEnv(P2P_TYPES.THUMB_HOLD, { holdTimestamp: heldAt });
          if (state.partnerHoldTimestamp > 0 && Math.abs(heldAt - state.partnerHoldTimestamp) < 10000) triggerThumbMatch();
          q('thumb-btn')?.classList.add('holding');
        };
        const stop = () => {
          if (!thumbHolding) return;
          const dur = Date.now() - heldAt; thumbHolding = false;
          state.myHoldTimestamp = 0;
          sendEnv(P2P_TYPES.THUMB_HOLD, { holdTimestamp: 0 });
          q('thumb-btn')?.classList.remove('holding');
          if (dur > 600 && !thumbMatchPulse && Math.abs(Date.now() - state.partnerHoldTimestamp) > 10000) {
            const t = { id: uid('toy'), type: 'THINKING_OF_YOU', title: 'Thinking of you', prompt: `${state.myName} held the Thumb Touch card to send warmth your way.`, myAnswer: 'Sent a quiet pulse', partnerAnswer: '', createdAt: Date.now(), updatedAt: Date.now() };
            state.threads.unshift(t); save();
            sendEnv(P2P_TYPES.INBOX_THREAD, { id: t.id, type: t.type, title: t.title, prompt: t.prompt, senderAnswer: t.myAnswer, receiverAnswer: '', createdAt: t.createdAt, updatedAt: t.updatedAt });
            showToast('Thinking of you sent', 'Added to Private Inbox');
          }
        };
        q('thumb-btn').onpointerdown = start;
        q('thumb-btn').onpointerup = stop;
        q('thumb-btn').onpointercancel = stop;
        q('thumb-btn').onpointerleave = stop;
      }
      drawStrokesOnCanvas(q('home-draw-preview'), state.latestDrawing?.strokes || []);
      const openDraw = () => openDrawingModal(state.latestDrawing?.strokes || [], (strokes, caption) => {
        const snap = { id: 'latest_board', strokes, senderDeviceId: state.myDeviceId, senderName: state.myName, caption: caption || 'Shared doodle', updatedAt: Date.now() };
        state.latestDrawing = snap; save();
        sendEnv(P2P_TYPES.DRAWING, { id: snap.id, strokesJson: JSON.stringify(strokes), senderDeviceId: snap.senderDeviceId, senderName: snap.senderName, caption: snap.caption, updatedAt: snap.updatedAt });
        showToast('Drawing Shared', 'Updated on Android & Web'); render();
      });
      if (q('open-draw-btn')) q('open-draw-btn').onclick = (e) => { e.stopPropagation(); openDraw(); };
      if (q('open-draw-card')) q('open-draw-card').onclick = openDraw;

      if (q('todo-add')) q('todo-add').onclick = () => {
        const title = q('todo-in').value.trim(); if (!title) return;
        const item = { id: uid('todo'), title, isCompleted: false, createdBy: state.myName, updatedAt: Date.now(), isDeleted: false };
        state.todos.unshift(item); save(); sendEnv(P2P_TYPES.TODO_UPSERT, item); render();
      };
      document.querySelectorAll('[data-todo-toggle]').forEach((b) => b.onclick = () => {
        const t = state.todos.find((x) => x.id === b.dataset.todoToggle); if (!t) return;
        t.isCompleted = !t.isCompleted; t.updatedAt = Date.now();
        save(); sendEnv(P2P_TYPES.TODO_UPSERT, t); render();
      });
      document.querySelectorAll('[data-todo-del]').forEach((b) => b.onclick = () => {
        const t = state.todos.find((x) => x.id === b.dataset.todoDel); if (!t) return;
        t.isDeleted = true; t.updatedAt = Date.now();
        save(); sendEnv(P2P_TYPES.TODO_UPSERT, t); render();
      });
    }

    if (state.tab === 'inbox') {
      document.querySelectorAll('[data-iseg]').forEach((b) => b.onclick = () => { state.inboxSeg = b.dataset.iseg; render(); });
      const todayKey = epochToKey(todayEpochDay());
      const daily = state.dailyAnswers[`daily_${todayKey}`] || Object.values(state.dailyAnswers)[0];
      if (daily) {
        const dqObj = { id: daily.questionId, deckId: daily.deckId, prompt: daily.prompt, format: daily.format, optionA: daily.optionA, optionB: daily.optionB };
        if (q('daily-a')) q('daily-a').onclick = () => submitQuestionAnswer(daily.id, dqObj, daily.deckTitle, daily.optionA);
        if (q('daily-b')) q('daily-b').onclick = () => submitQuestionAnswer(daily.id, dqObj, daily.deckTitle, daily.optionB);
        if (q('daily-sub')) q('daily-sub').onclick = () => submitQuestionAnswer(daily.id, dqObj, daily.deckTitle, q('daily-in').value);
      }
      document.querySelectorAll('[data-deck]').forEach((b) => b.onclick = () => {
        const d = DECKS.find((x) => x.id === b.dataset.deck);
        if (d.isPremium && !state.isPremium) {
          if (state.gemBalance >= 20) {
            state.isPremium = true; state.gemBalance -= 20; save();
            sendEnv(P2P_TYPES.COUPLE_META, { isPremium: true, updatedAt: Date.now() });
            showToast('Plus Decks Unlocked!', 'Enjoy Would You Rather & Deep Questions'); render();
          } else showToast('Need 20 Gems', 'Answer daily questions to earn +10 gems');
        } else openDeckModal(d);
      });
      document.querySelectorAll('[data-thread]').forEach((b) => b.onclick = () => {
        const t = state.threads.find((x) => x.id === b.dataset.thread); if (t) openThreadModal(t);
      });
    }

    if (state.tab === 'games') {
      if (q('clear-invite')) q('clear-invite').onclick = () => { state.activeGameInvite = ''; save(); sendEnv(P2P_TYPES.COUPLE_META, { activeGameInvite: '', updatedAt: Date.now() }); render(); };
      document.querySelectorAll('[data-gseg]').forEach((b) => b.onclick = () => { state.gameSeg = b.dataset.gseg; render(); });
      if (q('inv-ttt')) q('inv-ttt').onclick = () => { state.activeGameInvite = 'Tic Tac Toe'; save(); sendEnv(P2P_TYPES.COUPLE_META, { activeGameInvite: 'Tic Tac Toe', updatedAt: Date.now() }); showToast('Invite Sent', 'Waiting in Tic Tac Toe'); render(); };
      if (q('ttt-reset')) q('ttt-reset').onclick = () => { state.ttt = { board: Array(9).fill(''), nextSymbol: 'X', winnerSymbol: '', winningIndices: [] }; save(); sendEnv(P2P_TYPES.GAME_STATE, { id: 'TTT', stateJson: JSON.stringify(state.ttt), currentTurnDeviceId: state.myDeviceId, winnerLabel: '', isActive: true, updatedAt: Date.now() }); render(); };
      document.querySelectorAll('[data-ttt]').forEach((b) => b.onclick = () => {
        const i = Number(b.dataset.ttt);
        if (state.ttt.winnerSymbol || state.ttt.board[i]) return;
        state.ttt.board[i] = state.ttt.nextSymbol;
        const [w, line] = checkTtt(state.ttt.board);
        state.ttt.nextSymbol = state.ttt.nextSymbol === 'X' ? 'O' : 'X';
        state.ttt.winnerSymbol = w; state.ttt.winningIndices = line;
        if (w === 'X') { state.winsTttMe++; sendEnv(P2P_TYPES.COUPLE_META, { winsTtt: state.winsTttMe, updatedAt: Date.now() }); }
        save(); sendEnv(P2P_TYPES.GAME_STATE, { id: 'TTT', stateJson: JSON.stringify(state.ttt), currentTurnDeviceId: state.myDeviceId, winnerLabel: w, isActive: true, updatedAt: Date.now() }); render();
      });

      if (q('inv-c4')) q('inv-c4').onclick = () => { state.activeGameInvite = 'Connect 4'; save(); sendEnv(P2P_TYPES.COUPLE_META, { activeGameInvite: 'Connect 4', updatedAt: Date.now() }); showToast('Invite Sent', 'Waiting in Connect 4'); render(); };
      if (q('c4-reset')) q('c4-reset').onclick = () => { state.c4 = { cols: 7, rows: 6, board: Array(42).fill(''), nextColor: 'R', winnerColor: '', winningIndices: [], lastDropIndex: -1 }; save(); sendEnv(P2P_TYPES.GAME_STATE, { id: 'C4', stateJson: JSON.stringify(state.c4), currentTurnDeviceId: state.myDeviceId, winnerLabel: '', isActive: true, updatedAt: Date.now() }); render(); };
      document.querySelectorAll('[data-c4col]').forEach((b) => b.onclick = () => {
        if (state.c4.winnerColor) return;
        const col = Number(b.dataset.c4col);
        let row = -1;
        for (let r = 5; r >= 0; r--) if (!state.c4.board[r * 7 + col]) { row = r; break; }
        if (row === -1) return;
        state.c4.board[row * 7 + col] = state.c4.nextColor;
        const [w, line] = checkC4(state.c4.board, 6, 7);
        state.c4.nextColor = state.c4.nextColor === 'R' ? 'Y' : 'R';
        state.c4.winnerColor = w; state.c4.winningIndices = line; state.c4.lastDropIndex = row * 7 + col;
        if (w === 'R') { state.winsC4Me++; sendEnv(P2P_TYPES.COUPLE_META, { winsC4: state.winsC4Me, updatedAt: Date.now() }); }
        save(); sendEnv(P2P_TYPES.GAME_STATE, { id: 'C4', stateJson: JSON.stringify(state.c4), currentTurnDeviceId: state.myDeviceId, winnerLabel: w, isActive: true, updatedAt: Date.now() }); render();
      });

      const pushGame = (id, obj, label) => {
        save();
        sendEnv(P2P_TYPES.GAME_STATE, { id, stateJson: JSON.stringify(obj), currentTurnDeviceId: state.myDeviceId, winnerLabel: label || '', isActive: true, updatedAt: Date.now() });
        render();
      };
      const sendInv = (name) => {
        state.activeGameInvite = name; save();
        sendEnv(P2P_TYPES.COUPLE_META, { activeGameInvite: name, updatedAt: Date.now() });
        showToast('Invite Sent', `Waiting in ${name}`); render();
      };

      // Truth or Dare
      if (q('inv-tod')) q('inv-tod').onclick = () => sendInv('Truth or Dare');
      document.querySelectorAll('[data-todheat]').forEach((b) => b.onclick = () => { state.tod.heatLevel = b.dataset.todheat; pushGame('TOD', state.tod); });
      const drawTod = (kind) => {
        const type = kind === 'RANDOM' ? (Math.random() < 0.5 ? 'TRUTH' : 'DARE') : kind;
        const base = type === 'TRUTH' ? (TOD_TRUTHS[state.tod.heatLevel] || []) : (TOD_DARES[state.tod.heatLevel] || []);
        const cust = (state.tod.customPrompts || []).filter((c) => c.type === type && c.heatLevel === state.tod.heatLevel).map((c) => c.prompt);
        const pool = [...base, ...cust];
        state.tod.activeType = type;
        state.tod.currentPrompt = pool[Math.floor(Math.random() * pool.length)] || 'Share a sweet thought!';
        state.tod.turnName = state.myName;
        pushGame('TOD', state.tod, `${type} · ${state.tod.heatLevel}`);
      };
      if (q('tod-truth')) q('tod-truth').onclick = () => drawTod('TRUTH');
      if (q('tod-dare')) q('tod-dare').onclick = () => drawTod('DARE');
      if (q('tod-mix')) q('tod-mix').onclick = () => drawTod('RANDOM');
      const finishTod = (st) => {
        if (!state.tod.currentPrompt) return;
        state.tod.history = [...(state.tod.history || []), { type: state.tod.activeType, heatLevel: state.tod.heatLevel, prompt: state.tod.currentPrompt, completedBy: state.myName, status: st }].slice(-12);
        if (st === 'DONE') state.tod.completedCount = (state.tod.completedCount || 0) + 1;
        state.tod.currentPrompt = ''; state.tod.activeType = ''; state.tod.turnName = state.partnerName;
        pushGame('TOD', state.tod);
      };
      if (q('tod-done')) q('tod-done').onclick = () => finishTod('DONE');
      if (q('tod-skip')) q('tod-skip').onclick = () => finishTod('SKIPPED');
      if (q('tod-cust-add')) q('tod-cust-add').onclick = () => {
        const txt = q('tod-cust-in').value.trim(); if (!txt) return;
        const type = q('tod-cust-type').value;
        state.tod.customPrompts = [...(state.tod.customPrompts || []), { type, heatLevel: state.tod.heatLevel, prompt: txt }].slice(-20);
        state.tod.activeType = type; state.tod.currentPrompt = txt;
        pushGame('TOD', state.tod, `Custom ${type}`);
      };

      // Roleplays
      if (q('inv-rp')) q('inv-rp').onclick = () => sendInv(`Roleplay: ${state.rp.title}`);
      document.querySelectorAll('[data-rpcat]').forEach((b) => b.onclick = () => { state.rp.category = b.dataset.rpcat; pushGame('RP', state.rp); });
      document.querySelectorAll('[data-rpid]').forEach((b) => b.onclick = () => {
        const sc = ROLEPLAYS.find((x) => x.id === b.dataset.rpid) || ROLEPLAYS[0];
        state.rp = { category: state.rp.category, scenarioId: sc.id, title: sc.title, vibe: sc.vibe, setting: sc.setting, roleA: sc.roleA, roleB: sc.roleB, opener: sc.opener, activeTwist: '', swappedRoles: false, messages: [] };
        pushGame('RP', state.rp, sc.title);
      });
      if (q('rp-swap')) q('rp-swap').onclick = () => { state.rp.swappedRoles = !state.rp.swappedRoles; pushGame('RP', state.rp, state.rp.title); };
      if (q('rp-twist')) q('rp-twist').onclick = () => {
        const sc = ROLEPLAYS.find((x) => x.id === state.rp.scenarioId);
        if (!sc) return;
        const opts = sc.twists.filter((t) => t !== state.rp.activeTwist);
        state.rp.activeTwist = (opts.length ? opts : sc.twists)[Math.floor(Math.random() * (opts.length || sc.twists.length))];
        pushGame('RP', state.rp, state.rp.title);
      };
      const sendRpMsg = () => {
        const inp = q('rp-in'); const txt = inp ? inp.value.trim() : ''; if (!txt) return;
        const role = !state.rp.swappedRoles ? state.rp.roleA : state.rp.roleB;
        state.rp.messages = [...(state.rp.messages || []), { senderName: state.myName, roleLabel: role, text: txt, timestamp: Date.now() }].slice(-30);
        pushGame('RP', state.rp, state.rp.title);
      };
      if (q('rp-send')) q('rp-send').onclick = sendRpMsg;
      if (q('rp-in')) q('rp-in').onkeydown = (e) => { if (e.key === 'Enter') sendRpMsg(); };

      // Desire Dice
      if (q('inv-dice')) q('inv-dice').onclick = () => sendInv('Desire Dice');
      document.querySelectorAll('[data-diceheat]').forEach((b) => b.onclick = () => { state.dice.heatLevel = b.dataset.diceheat; pushGame('DICE', state.dice); });
      if (q('dice-roll')) q('dice-roll').onclick = () => {
        const d = DICE_DECKS[state.dice.heatLevel] || DICE_DECKS.FLIRTY;
        const action = d.a[Math.floor(Math.random() * d.a.length)];
        const target = d.t[Math.floor(Math.random() * d.t.length)];
        const duration = d.d[Math.floor(Math.random() * d.d.length)];
        const summary = `${action} · ${target} · ${duration}`;
        state.dice = { ...state.dice, action, target, duration, rolledBy: state.myName, rollCount: (state.dice.rollCount || 0) + 1, history: [...(state.dice.history || []), summary].slice(-6) };
        pushGame('DICE', state.dice, summary);
      };

      // Love Roulette
      if (q('inv-rl')) q('inv-rl').onclick = () => sendInv('Love Roulette');
      document.querySelectorAll('[data-rlheat]').forEach((b) => b.onclick = () => { state.roulette = { ...state.roulette, heatLevel: b.dataset.rlheat, lastResult: '', selectedIndex: -1, completed: false }; pushGame('ROULETTE', state.roulette); });
      drawRouletteWheel(q('rl-canvas'), ROULETTE_SEGMENTS[state.roulette.heatLevel] || ROULETTE_SEGMENTS.FLIRTY, state.roulette.rotationDegrees || 0);
      if (q('rl-spin')) q('rl-spin').onclick = () => {
        const segs = ROULETTE_SEGMENTS[state.roulette.heatLevel] || ROULETTE_SEGMENTS.FLIRTY;
        const idx = Math.floor(Math.random() * segs.length);
        const slice = 360 / segs.length;
        const base = (Math.floor((state.roulette.rotationDegrees || 0) / 360) + 5) * 360;
        const rot = base + (360 - (idx * slice + slice / 2));
        state.roulette = { ...state.roulette, selectedIndex: idx, rotationDegrees: rot, lastResult: segs[idx], spunBy: state.myName, completed: false, spinCount: (state.roulette.spinCount || 0) + 1 };
        pushGame('ROULETTE', state.roulette, segs[idx]);
      };
      if (q('rl-done')) q('rl-done').onclick = () => { state.roulette.completed = true; pushGame('ROULETTE', state.roulette, 'Done!'); showToast('Challenge Complete!', state.roulette.lastResult); };

      // Draw & Guess Packs & Clear
      drawStrokesOnCanvas(q('dg-preview'), state.dg.strokes || []);
      const openDg = () => openDrawingModal(state.dg.strokes || [], (strokes) => {
        state.dg.strokes = strokes;
        pushGame('DG', state.dg, '');
      });
      if (q('dg-draw-btn')) q('dg-draw-btn').onclick = openDg;
      if (q('dg-preview')) q('dg-preview').onclick = openDg;
      if (q('dg-clear')) q('dg-clear').onclick = () => { state.dg.strokes = []; pushGame('DG', state.dg, ''); };
      const pickDgWord = (pack) => {
        const list = DRAW_PACKS[pack] || DRAW_PROMPTS;
        const p = list[Math.floor(Math.random() * list.length)];
        state.dgPack = pack;
        state.dg = { word: p[0], hint: p[1], drawerRole: 'WEB', strokes: [], guesses: [], solvedBy: '' };
        pushGame('DG', state.dg, '');
      };
      document.querySelectorAll('[data-dgpack]').forEach((b) => b.onclick = () => pickDgWord(b.dataset.dgpack));
      if (q('dg-next')) q('dg-next').onclick = () => pickDgWord(state.dgPack || 'COZY');
      const submitDg = () => {
        const txt = q('dg-in').value.trim(); if (!txt) return;
        const ok = txt.toLowerCase() === state.dg.word.toLowerCase();
        state.dg.guesses.push({ senderName: state.myName, text: txt, isCorrect: ok });
        if (ok && !state.dg.solvedBy) {
          state.dg.solvedBy = state.myName; state.winsDgMe++;
          sendEnv(P2P_TYPES.COUPLE_META, { winsDg: state.winsDgMe, updatedAt: Date.now() });
          showToast('Correct Guess!', `The word was ${state.dg.word}`);
        }
        pushGame('DG', state.dg, state.dg.solvedBy);
      };
      if (q('dg-sub')) q('dg-sub').onclick = submitDg;
      if (q('dg-in')) q('dg-in').onkeydown = (e) => { if (e.key === 'Enter') submitDg(); };
    }

    if (state.tab === 'dates') {
      document.querySelectorAll('[data-dseg]').forEach((b) => b.onclick = () => { state.dateSeg = b.dataset.dseg; render(); });
      document.querySelectorAll('[data-cat]').forEach((b) => b.onclick = () => { state.dateCat = b.dataset.cat; render(); });
      document.querySelectorAll('[data-en]').forEach((b) => b.onclick = () => { state.dateEnergy = b.dataset.en; render(); });
      if (q('toggle-ld')) q('toggle-ld').onclick = () => { state.dateLD = !state.dateLD; render(); };
      document.querySelectorAll('[data-save-date]').forEach((b) => b.onclick = () => {
        const id = b.dataset.saveDate;
        const cur = state.dateMeta[id] || { isSavedToBucket: false, bucketStatus: 'NONE', targetDate: '' };
        const nextSaved = !cur.isSavedToBucket;
        const upd = { isSavedToBucket: nextSaved, bucketStatus: nextSaved ? 'PLANNED' : 'NONE', targetDate: cur.targetDate || '', updatedAt: Date.now() };
        state.dateMeta[id] = upd; save();
        sendEnv(P2P_TYPES.DATE_IDEA_UPDATE, { id, ...upd }); render();
      });
      document.querySelectorAll('[data-bstat]').forEach((b) => b.onclick = () => {
        const [id, status] = b.dataset.bstat.split(':');
        const cur = state.dateMeta[id] || { isSavedToBucket: true, targetDate: '' };
        const upd = { ...cur, bucketStatus: status, updatedAt: Date.now() };
        state.dateMeta[id] = upd; save(); sendEnv(P2P_TYPES.DATE_IDEA_UPDATE, { id, ...upd }); render();
      });
      document.querySelectorAll('[data-bdate]').forEach((b) => b.onclick = () => {
        const id = b.dataset.bdate;
        const cur = state.dateMeta[id] || { isSavedToBucket: true, bucketStatus: 'PLANNED', targetDate: '' };
        const val = prompt('Target date (e.g., Next Friday):', cur.targetDate || '');
        if (val != null) {
          const upd = { ...cur, targetDate: val.trim(), updatedAt: Date.now() };
          state.dateMeta[id] = upd; save(); sendEnv(P2P_TYPES.DATE_IDEA_UPDATE, { id, ...upd }); render();
        }
      });
    }

    if (state.tab === 'profile') {
      const extractCode = (raw) => {
        const m = String(raw || '').match(/[?&]code=([A-Za-z0-9]{6})/i);
        if (m) return m[1].toUpperCase();
        const cleaned = String(raw || '').trim().toUpperCase().replace(/[^A-Z0-9]/g, '');
        return cleaned.length === 6 ? cleaned : '';
      };
      if (q('code-in')) q('code-in').oninput = (e) => {
        const raw = String(e.target.value || '');
        const m = raw.match(/[?&]code=([A-Za-z0-9]{6})/i);
        if (m && q('host-in') && /^https?:\/\//i.test(raw)) {
          q('host-in').value = raw.split('?')[0].replace(/^https?:\/\//i, '').replace(/\/.*$/, '');
        }
      };
      if (q('host-in')) q('host-in').oninput = (e) => {
        const m = String(e.target.value || '').match(/[?&]code=([A-Za-z0-9]{6})/i);
        if (m && q('code-in')) q('code-in').value = m[1].toUpperCase();
      };
      if (q('connect-btn')) q('connect-btn').onclick = () => {
        const rawHost = q('host-in') ? q('host-in').value : '';
        const rawCode = q('code-in') ? q('code-in').value : '';
        const useAddr = /^https?:\/\//i.test(rawCode) ? rawCode : rawHost;
        const code = extractCode(rawCode) || extractCode(rawHost);
        connectToHost(useAddr, code);
      };
      if (q('disconnect-btn')) q('disconnect-btn').onclick = () => { disconnectHost(true); render(); };
      if (q('save-profile')) q('save-profile').onclick = () => {
        state.myName = q('me-name').value.trim() || state.myName;
        state.myStatus = q('me-status').value.trim() || state.myStatus;
        state.partnerName = q('pt-name').value.trim() || state.partnerName;
        save(); sendEnv(P2P_TYPES.COUPLE_META, { partnerName: state.myName, statusText: state.myStatus, updatedAt: Date.now() });
        showToast('Profile Saved', 'Synced to partner'); render();
      };
      if (q('unlock-plus')) q('unlock-plus').onclick = () => {
        if (state.gemBalance >= 20) {
          state.isPremium = true; state.gemBalance -= 20; save();
          sendEnv(P2P_TYPES.COUPLE_META, { isPremium: true, updatedAt: Date.now() });
          showToast('Plus Decks Unlocked!', 'All 60 questions available'); render();
        } else showToast('Need 20 Gems', 'Answer daily questions to earn +10 gems');
      };
    }
  }

  document.querySelectorAll('[data-tab]').forEach((b) => {
    b.onclick = () => { state.tab = b.dataset.tab; render(); };
  });

  if ('serviceWorker' in navigator && window.location.protocol.startsWith('http')) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }

  // Auto-connect when opened directly from Android's embedded server OR a public tunnel (?code=XXXXXX)
  const servedHost = window.location.hostname || '';
  const shouldAutoConnect = window.location.port === '45822' ||
    /lhr\.life|lhrtunnel\.link|pinggy|serveo|ngrok|trycloudflare\.com|loca\.lt/i.test(servedHost);

  render();

  // Auto-reconnect promptly when browser tab comes back to foreground or network recovers
  const resumeIfNeeded = () => {
    if (manualDisconnect || !state.hostAddress || state.pairingCode.length !== 6) return;
    if (ws && ws.readyState === WebSocket.OPEN) {
      lastServerActivityAt = Date.now();
      sendEnv(P2P_TYPES.HEARTBEAT, '');
    } else if (!ws || ws.readyState === WebSocket.CLOSED) {
      reconnectAttempt = 0;
      connectToHost(state.hostAddress, state.pairingCode, true);
    }
  };
  document.addEventListener('visibilitychange', () => { if (!document.hidden) resumeIfNeeded(); });
  window.addEventListener('online', resumeIfNeeded);

  if (state.hostAddress && state.pairingCode.length === 6 && shouldAutoConnect) {
    connectToHost(state.hostAddress, state.pairingCode, false);
  }
})();

package com.example.sim.data

import com.example.sim.model.AgeRating
import com.example.sim.model.DemographicGroup
import com.example.sim.model.Programme
import com.example.sim.model.ProgrammeGenre

object ProgrammeCatalog {

  private data class SeedSpec(
    val title: String,
    val desc: String,
    val genre: ProgrammeGenre,
    val year: Int,
    val quality: Int,
    val popularity: Int,
    val duration: Int,
    val price: Int,
    val rights: Int,
    val age: AgeRating,
  )

  private fun demoAppeal(genre: ProgrammeGenre, quality: Int, age: AgeRating): Map<DemographicGroup, Int> {
    val base = when (genre) {
      ProgrammeGenre.CARTOON -> mapOf(
        DemographicGroup.CHILDREN to 95,
        DemographicGroup.TEENS to 64,
        DemographicGroup.YOUNG_ADULTS to 35,
        DemographicGroup.WORKING_ADULTS to 18,
        DemographicGroup.OLDER_ADULTS to 10,
        DemographicGroup.NIGHT_OWLS to 28,
      )
      ProgrammeGenre.MOVIE -> mapOf(
        DemographicGroup.CHILDREN to if (age == AgeRating.ALL_AGES || age == AgeRating.PARENTAL_GUIDANCE) 55 else 8,
        DemographicGroup.TEENS to 72,
        DemographicGroup.YOUNG_ADULTS to 88,
        DemographicGroup.WORKING_ADULTS to 82,
        DemographicGroup.OLDER_ADULTS to 60,
        DemographicGroup.NIGHT_OWLS to 74,
      )
      ProgrammeGenre.SERIES -> mapOf(
        DemographicGroup.CHILDREN to 22,
        DemographicGroup.TEENS to 66,
        DemographicGroup.YOUNG_ADULTS to 85,
        DemographicGroup.WORKING_ADULTS to 80,
        DemographicGroup.OLDER_ADULTS to 58,
        DemographicGroup.NIGHT_OWLS to 64,
      )
      ProgrammeGenre.SITCOM -> mapOf(
        DemographicGroup.CHILDREN to 54,
        DemographicGroup.TEENS to 78,
        DemographicGroup.YOUNG_ADULTS to 86,
        DemographicGroup.WORKING_ADULTS to 84,
        DemographicGroup.OLDER_ADULTS to 62,
        DemographicGroup.NIGHT_OWLS to 50,
      )
      ProgrammeGenre.DOCUMENTARY -> mapOf(
        DemographicGroup.CHILDREN to 18,
        DemographicGroup.TEENS to 30,
        DemographicGroup.YOUNG_ADULTS to 58,
        DemographicGroup.WORKING_ADULTS to 78,
        DemographicGroup.OLDER_ADULTS to 90,
        DemographicGroup.NIGHT_OWLS to 66,
      )
      ProgrammeGenre.GAME_SHOW -> mapOf(
        DemographicGroup.CHILDREN to 44,
        DemographicGroup.TEENS to 56,
        DemographicGroup.YOUNG_ADULTS to 64,
        DemographicGroup.WORKING_ADULTS to 76,
        DemographicGroup.OLDER_ADULTS to 86,
        DemographicGroup.NIGHT_OWLS to 40,
      )
      ProgrammeGenre.SPORTS -> mapOf(
        DemographicGroup.CHILDREN to 35,
        DemographicGroup.TEENS to 74,
        DemographicGroup.YOUNG_ADULTS to 90,
        DemographicGroup.WORKING_ADULTS to 84,
        DemographicGroup.OLDER_ADULTS to 62,
        DemographicGroup.NIGHT_OWLS to 58,
      )
      ProgrammeGenre.NEWS -> mapOf(
        DemographicGroup.CHILDREN to 8,
        DemographicGroup.TEENS to 24,
        DemographicGroup.YOUNG_ADULTS to 58,
        DemographicGroup.WORKING_ADULTS to 85,
        DemographicGroup.OLDER_ADULTS to 92,
        DemographicGroup.NIGHT_OWLS to 45,
      )
      ProgrammeGenre.FILLER -> mapOf(
        DemographicGroup.CHILDREN to 20,
        DemographicGroup.TEENS to 25,
        DemographicGroup.YOUNG_ADULTS to 32,
        DemographicGroup.WORKING_ADULTS to 36,
        DemographicGroup.OLDER_ADULTS to 48,
        DemographicGroup.NIGHT_OWLS to 52,
      )
    }
    return base.mapValues { (_, v) ->
      ((v * 0.8 + quality * 0.2).toInt()).coerceIn(5, 99)
    }
  }

  val allProgrammes: List<Programme> by lazy {
    val specs = listOf(
      // --- FILMS (24) ---
      SeedSpec("Neon Precinct 1999", "Cyber-cop Frank Voltage cleans up Metro Sector 7 on rollerblades.", ProgrammeGenre.MOVIE, 1994, 78, 86, 2, 7400, 4, AgeRating.TEEN_14),
      SeedSpec("Laser Falcon Strike", "A renegade air force pilot battles rogue satellites with pure grit.", ProgrammeGenre.MOVIE, 1991, 74, 82, 2, 6200, 4, AgeRating.TEEN_14),
      SeedSpec("Grandma's Kung-Fu Bakery", "Sweet buns by day, spinning heel kicks against mobsters by night.", ProgrammeGenre.MOVIE, 1993, 72, 79, 2, 5100, 5, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Dial-Up of Doom", "A 14.4k modem accidentally awakens a sentient spreadsheet.", ProgrammeGenre.MOVIE, 1995, 65, 76, 2, 4600, 4, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Thunder Over Suburbia", "Two rival lawnmower dads escalate neighborhood warfare.", ProgrammeGenre.MOVIE, 1992, 69, 73, 2, 4200, 5, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Midnight Cargo Express", "Smugglers discover their cargo crate contains a talking panda.", ProgrammeGenre.MOVIE, 1989, 64, 68, 2, 3400, 5, AgeRating.ALL_AGES),
      SeedSpec("Crimson Beepers", "Wall Street brokers race across Manhattan after pagers malfunction.", ProgrammeGenre.MOVIE, 1994, 81, 80, 2, 6800, 4, AgeRating.TEEN_14),
      SeedSpec("Camp Mosquito Reunion", "1970s campers return to find the lake full of giant mutant frogs.", ProgrammeGenre.MOVIE, 1986, 54, 66, 2, 2600, 6, AgeRating.TEEN_14),
      SeedSpec("The Cassette Conspiracy", "A wedding DJ stumbles on top-secret political karaoke tapes.", ProgrammeGenre.MOVIE, 1990, 76, 74, 2, 5200, 4, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Galactic Pizzeria", "Deep-space delivery drivers fight asteroid pirates for a 30-minute guarantee.", ProgrammeGenre.MOVIE, 1993, 68, 77, 2, 4500, 5, AgeRating.ALL_AGES),
      SeedSpec("Velvet Suitcase", "Award-winning noir mystery set inside a rainy 1964 train terminal.", ProgrammeGenre.MOVIE, 1978, 91, 75, 2, 7800, 3, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Operation Skateboard", "Radical teens foil a greedy mall developer using half-pipes.", ProgrammeGenre.MOVIE, 1992, 62, 80, 2, 4100, 5, AgeRating.ALL_AGES),
      SeedSpec("Volcano Holiday", "An optimistic travel agent books a honeymoon on an active caldera.", ProgrammeGenre.MOVIE, 1991, 70, 72, 2, 4300, 4, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Titanium Judo Cop", "Half man, half VHS VCR, all justice on the mean streets.", ProgrammeGenre.MOVIE, 1994, 66, 84, 2, 5400, 5, AgeRating.TEEN_14),
      SeedSpec("The Third Floppy Disk", "An accountant finds hidden offshore codes on a 3.5-inch diskette.", ProgrammeGenre.MOVIE, 1995, 79, 78, 2, 6400, 4, AgeRating.TEEN_14),
      SeedSpec("Arctic Icebreaker 2", "Submarines clash beneath the pole in this blockbuster 3-hour epic.", ProgrammeGenre.MOVIE, 1993, 88, 90, 3, 11800, 3, AgeRating.TEEN_14),
      SeedSpec("Golden Valley Chronicles", "Sweeping 3-hour frontier saga of railroads, feuds, and dust storms.", ProgrammeGenre.MOVIE, 1984, 92, 82, 3, 10500, 3, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Phantom of the Video Store", "Late fees turn deadly in this campy 1988 horror comedy.", ProgrammeGenre.MOVIE, 1988, 56, 71, 2, 2900, 6, AgeRating.MATURE_18),
      SeedSpec("Vampire Taxi", "Night-shift cabbie offers eternal life and zero surge pricing.", ProgrammeGenre.MOVIE, 1990, 60, 67, 2, 3100, 5, AgeRating.MATURE_18),
      SeedSpec("Puppy Astronaut", "A golden retriever accidentally launches aboard Shuttle Endeavour-B.", ProgrammeGenre.MOVIE, 1992, 63, 79, 2, 4400, 5, AgeRating.ALL_AGES),
      SeedSpec("Double Espresso Murder", "A Seattle barista solves crimes between foamy cappuccinos.", ProgrammeGenre.MOVIE, 1994, 75, 73, 2, 5000, 4, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Steel Highway", "Long-haul truckers unite against an automated tollway cartel.", ProgrammeGenre.MOVIE, 1985, 71, 75, 2, 4000, 5, AgeRating.TEEN_14),
      SeedSpec("Baroness of Monte Carlo", "High-stakes espionage on yachts and grand prix circuits.", ProgrammeGenre.MOVIE, 1981, 84, 76, 2, 6600, 4, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Monster Truck Summer", "Crush-car champions take on corrupt city inspectors.", ProgrammeGenre.MOVIE, 1991, 58, 77, 2, 3500, 6, AgeRating.ALL_AGES),

      // --- SERIES (18) ---
      SeedSpec("Harbor Patrol '95", "Sun-drenched speedboats, sunglasses, and coastal smuggling busts.", ProgrammeGenre.SERIES, 1995, 77, 85, 1, 3600, 6, AgeRating.TEEN_14),
      SeedSpec("General Clinic", "Dramatic stethoscope glances and elevator confessions at St. Jude.", ProgrammeGenre.SERIES, 1994, 83, 88, 1, 4500, 6, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Starship Odyssey 7", "Crew of the USS Horizon negotiates peace with gelatinous diplomats.", ProgrammeGenre.SERIES, 1993, 86, 87, 1, 4800, 5, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("X-Files of Pine Creek", "Small-town sheriff investigates glowing barns and suspicious owls.", ProgrammeGenre.SERIES, 1994, 80, 84, 1, 4100, 6, AgeRating.TEEN_14),
      SeedSpec("Metro Detective Unit", "Gritty fluorescent-lit precinct drama with nonstop pager alerts.", ProgrammeGenre.SERIES, 1992, 85, 79, 1, 4000, 6, AgeRating.TEEN_14),
      SeedSpec("Bayfront Lifeguards", "Slow-motion beach sprints and dramatic jet-ski rescues.", ProgrammeGenre.SERIES, 1993, 62, 89, 1, 3900, 6, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Beacon Hill Lawyers", "Sharp suits, mahogany desks, and last-minute surprise witnesses.", ProgrammeGenre.SERIES, 1991, 82, 75, 1, 3700, 6, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Highway Knight", "Lone biker with a talking leather jacket helps roadside diners.", ProgrammeGenre.SERIES, 1987, 65, 78, 1, 2700, 8, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Dynasty of Vineyards", "Shoulder pads, champagne betrayals, and missing wills in Napa.", ProgrammeGenre.SERIES, 1988, 70, 74, 1, 2800, 7, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Rescue Chopper 9", "Real-time mountain airlifts and intense radio chatter.", ProgrammeGenre.SERIES, 1994, 74, 77, 1, 3200, 6, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Quantum Courier", "Every week our hero leaps into a different 1970s profession.", ProgrammeGenre.SERIES, 1992, 79, 80, 1, 3500, 6, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Bayside High 90211", "Locker drama, convertibles, and high-stakes prom committees.", ProgrammeGenre.SERIES, 1993, 67, 86, 1, 3400, 7, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Inspector Fogarty", "Rumpled trench coat detective solves murders before lunch.", ProgrammeGenre.SERIES, 1985, 84, 73, 1, 3100, 7, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Pacific Cargo", "Bush pilots haul urgent supplies across stormy island chains.", ProgrammeGenre.SERIES, 1990, 72, 69, 1, 2500, 7, AgeRating.ALL_AGES),
      SeedSpec("Clockwork Bureau", "Victorian inventors secretly stop rogue steam-powered automata.", ProgrammeGenre.SERIES, 1995, 78, 72, 1, 3300, 5, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Midnight Caller Radio", "Late-night talk host untangles anonymous confessions on air.", ProgrammeGenre.SERIES, 1991, 76, 70, 1, 2600, 7, AgeRating.TEEN_14),
      SeedSpec("CyberNet Squad", "Teen hackers battle evil mainframe viruses in virtual neon grids.", ProgrammeGenre.SERIES, 1995, 63, 76, 1, 2900, 6, AgeRating.ALL_AGES),
      SeedSpec("Sunset Manor", "Soap opera secrets behind the hedge of Palm Springs' richest street.", ProgrammeGenre.SERIES, 1989, 64, 72, 1, 2200, 8, AgeRating.PARENTAL_GUIDANCE),

      // --- SITCOMS (16) ---
      SeedSpec("Apartment 4B", "Four perpetually caffeinated twenty-somethings share one couch.", ProgrammeGenre.SITCOM, 1994, 85, 92, 1, 4900, 6, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Step-Uncle Harry", "A bachelor magician moves in to raise three wise-cracking kids.", ProgrammeGenre.SITCOM, 1991, 71, 82, 1, 3100, 7, AgeRating.ALL_AGES),
      SeedSpec("Hardware Store Blues", "Grumpy tool-shop owner gives terrible advice on cable access.", ProgrammeGenre.SITCOM, 1993, 78, 84, 1, 3600, 6, AgeRating.ALL_AGES),
      SeedSpec("Waitress at Lou's", "Sarcastic diner staff roast eccentric regulars every Thursday.", ProgrammeGenre.SITCOM, 1989, 75, 77, 1, 2700, 8, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Professor Dad", "Absent-minded physics teacher turns the garage into chaos.", ProgrammeGenre.SITCOM, 1990, 73, 76, 1, 2600, 7, AgeRating.ALL_AGES),
      SeedSpec("Two Cats & A Couch", "Roommates argue over thermostat settings and rent checks.", ProgrammeGenre.SITCOM, 1995, 74, 80, 1, 3300, 6, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Mayor's Basement", "Clueless city hall interns misplace every municipal permit.", ProgrammeGenre.SITCOM, 1992, 79, 74, 1, 2900, 7, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Nanny from Nebraska", "Midwestern babysitter charms a snobby Manhattan mansion.", ProgrammeGenre.SITCOM, 1994, 72, 83, 1, 3400, 6, AgeRating.ALL_AGES),
      SeedSpec("Radio Shackles", "Misfit night-shift DJs run a struggling AM polka station.", ProgrammeGenre.SITCOM, 1988, 76, 71, 1, 2400, 8, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Bowling Alley Kings", "League night rivalries spill into family Thanksgiving dinners.", ProgrammeGenre.SITCOM, 1991, 68, 73, 1, 2300, 7, AgeRating.ALL_AGES),
      SeedSpec("Oh Brother, Again!", "Twin brothers accidentally marry into rival pizza empires.", ProgrammeGenre.SITCOM, 1993, 66, 75, 1, 2400, 7, AgeRating.ALL_AGES),
      SeedSpec("Suburban Aliens", "Three extraterrestrials try to pass as normal cul-de-sac neighbors.", ProgrammeGenre.SITCOM, 1995, 80, 85, 1, 4100, 6, AgeRating.ALL_AGES),
      SeedSpec("Motel Clover", "Quirky highway motel hosts stranded rock bands and UFO hunters.", ProgrammeGenre.SITCOM, 1987, 69, 68, 1, 1900, 8, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Dr. Awkward", "Neurotic dentist tries speed-dating in the 90s singles scene.", ProgrammeGenre.SITCOM, 1994, 77, 79, 1, 3200, 6, AgeRating.TEEN_14),
      SeedSpec("Mailroom Millionaire", "Goofy office temp inherits 51% of the conglomerate.", ProgrammeGenre.SITCOM, 1992, 70, 76, 1, 2700, 7, AgeRating.ALL_AGES),
      SeedSpec("Grandpa Moves In", "Tech-phobic grandfather declares war on the new microwave.", ProgrammeGenre.SITCOM, 1990, 72, 78, 1, 2500, 8, AgeRating.ALL_AGES),

      // --- CARTOONS (14) ---
      SeedSpec("Mega Robo-Badgers", "Five cybernetic badgers defend Forest City with toaster cannons.", ProgrammeGenre.CARTOON, 1994, 76, 89, 1, 2800, 8, AgeRating.ALL_AGES),
      SeedSpec("Captain Cereal!", "Saturday morning hero powered by crunchiness and marshmallows.", ProgrammeGenre.CARTOON, 1992, 69, 85, 1, 2300, 8, AgeRating.ALL_AGES),
      SeedSpec("Dino Skaters", "Radical velociraptors shred downtown ramps in neon shades.", ProgrammeGenre.CARTOON, 1993, 72, 88, 1, 2600, 8, AgeRating.ALL_AGES),
      SeedSpec("Pocket Ninjas", "Tiny origami warriors battle evil dust bunnies under the bed.", ProgrammeGenre.CARTOON, 1995, 79, 86, 1, 3000, 7, AgeRating.ALL_AGES),
      SeedSpec("Astro Duck Patrol", "Quacking starfighters protect the Milky Way from space cats.", ProgrammeGenre.CARTOON, 1990, 74, 82, 1, 2200, 8, AgeRating.ALL_AGES),
      SeedSpec("Professor Gizmo's Lab", "Slapstick science mishaps with an indestructible rubber dog.", ProgrammeGenre.CARTOON, 1989, 77, 79, 1, 2100, 9, AgeRating.ALL_AGES),
      SeedSpec("Turbo Hamsters", "Racing rodents zoom through PVC pipe grand prix tracks.", ProgrammeGenre.CARTOON, 1994, 68, 84, 1, 2400, 8, AgeRating.ALL_AGES),
      SeedSpec("Gargoyle Knights", "Stone guardians awaken at dusk to foil museum thieves.", ProgrammeGenre.CARTOON, 1994, 84, 83, 1, 3200, 7, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Silly Moose & Co.", "Classic slapstick woodland antics from the golden age of cel ink.", ProgrammeGenre.CARTOON, 1974, 81, 75, 1, 1800, 10, AgeRating.ALL_AGES),
      SeedSpec("Skateboard Wizards", "Spellcasting kids solve homework curses at Magic High.", ProgrammeGenre.CARTOON, 1993, 70, 80, 1, 2200, 8, AgeRating.ALL_AGES),
      SeedSpec("Bumper Car Detectives", "Carnival mascots crack mysteries between cotton candy breaks.", ProgrammeGenre.CARTOON, 1991, 64, 74, 1, 1700, 9, AgeRating.ALL_AGES),
      SeedSpec("Laser Llamas", "Andean alpacas equipped with jetpacks save lost hikers.", ProgrammeGenre.CARTOON, 1995, 73, 81, 1, 2500, 8, AgeRating.ALL_AGES),
      SeedSpec("Barnaby Bear's Bakery", "Gentle storybook adventures for early morning preschool viewers.", ProgrammeGenre.CARTOON, 1988, 75, 72, 1, 1600, 10, AgeRating.ALL_AGES),
      SeedSpec("Galaxy Mecha-Cats", "Giant transforming feline robots defend Neo-Tokyo.", ProgrammeGenre.CARTOON, 1992, 82, 87, 1, 3100, 7, AgeRating.ALL_AGES),

      // --- DOCUMENTARIES (14) ---
      SeedSpec("Secrets of the Deep Reef", "Narrated underwater voyage through bioluminescent trenches.", ProgrammeGenre.DOCUMENTARY, 1994, 90, 72, 1, 2600, 6, AgeRating.ALL_AGES),
      SeedSpec("How VHS Changed America", "Inside the magnetic tape revolution and neighborhood rental shops.", ProgrammeGenre.DOCUMENTARY, 1995, 84, 76, 1, 2400, 6, AgeRating.ALL_AGES),
      SeedSpec("Titans of Steel & Steam", "2-hour historical portrait of transcontinental locomotives.", ProgrammeGenre.DOCUMENTARY, 1991, 88, 68, 2, 3400, 5, AgeRating.ALL_AGES),
      SeedSpec("The Information Superhighway", "Modems, bulletin boards, and what 'the World Wide Web' might mean.", ProgrammeGenre.DOCUMENTARY, 1995, 82, 79, 1, 2700, 6, AgeRating.ALL_AGES),
      SeedSpec("Savannah Predators", "Cheetahs, wildebeest migrations, and dramatic sunset chases.", ProgrammeGenre.DOCUMENTARY, 1993, 89, 77, 1, 2800, 6, AgeRating.ALL_AGES),
      SeedSpec("Mysteries of Stone Circles", "Archaeologists debate ancient calendars and mysterious alignments.", ProgrammeGenre.DOCUMENTARY, 1990, 79, 74, 1, 2100, 7, AgeRating.ALL_AGES),
      SeedSpec("Inside Area 52", "Grainy camcorder interviews and desert radar tower rumors.", ProgrammeGenre.DOCUMENTARY, 1994, 70, 83, 1, 2500, 6, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Great Bridges of the World", "Engineering marvels that tamed roaring canyons and harbors.", ProgrammeGenre.DOCUMENTARY, 1989, 85, 64, 1, 1900, 7, AgeRating.ALL_AGES),
      SeedSpec("History of Arcade Cabinets", "From Pong to 16-bit fighters inside neon bowling alleys.", ProgrammeGenre.DOCUMENTARY, 1995, 81, 80, 1, 2500, 6, AgeRating.ALL_AGES),
      SeedSpec("Alpine Stormchasers", "Weather crews brave blizzards atop jagged mountain peaks.", ProgrammeGenre.DOCUMENTARY, 1992, 83, 71, 1, 2200, 6, AgeRating.ALL_AGES),
      SeedSpec("Lost Cities of Jade", "Aerial LiDAR previews and jungle canopy expeditions.", ProgrammeGenre.DOCUMENTARY, 1993, 87, 73, 1, 2600, 6, AgeRating.ALL_AGES),
      SeedSpec("Symphony of the Cosmos", "Hubble telescope snapshots set to sweeping orchestral synth.", ProgrammeGenre.DOCUMENTARY, 1994, 93, 78, 2, 4200, 4, AgeRating.ALL_AGES),
      SeedSpec("Dinosaurs: Bones & Giants", "Stop-motion reconstructions of Cretaceous titans.", ProgrammeGenre.DOCUMENTARY, 1993, 86, 84, 1, 2900, 6, AgeRating.ALL_AGES),
      SeedSpec("Retro Kitchens 1955–1985", "Nostalgic tour of avocado appliances and gelatin salads.", ProgrammeGenre.DOCUMENTARY, 1991, 74, 66, 1, 1500, 8, AgeRating.ALL_AGES),

      // --- GAME SHOWS (12) ---
      SeedSpec("Spin the Cash Wheel!", "Velvet tuxedos, brass fanfare, and giant spinning prize pegs.", ProgrammeGenre.GAME_SHOW, 1994, 76, 88, 1, 2900, 8, AgeRating.ALL_AGES),
      SeedSpec("Supermarket Dash '95", "Contestants sprint down aisles tossing frozen turkeys into carts.", ProgrammeGenre.GAME_SHOW, 1993, 72, 86, 1, 2600, 8, AgeRating.ALL_AGES),
      SeedSpec("Trivia Pyramid", "Sixty seconds of rapid-fire facts for a trip to Acapulco.", ProgrammeGenre.GAME_SHOW, 1991, 80, 81, 1, 2400, 8, AgeRating.ALL_AGES),
      SeedSpec("Blindfold Obstacle Panic", "Couples shout directions through foam-pit mazes.", ProgrammeGenre.GAME_SHOW, 1995, 68, 84, 1, 2300, 8, AgeRating.ALL_AGES),
      SeedSpec("Guess That Jingle!", "Hum three notes of a soda commercial to win a home stereo.", ProgrammeGenre.GAME_SHOW, 1990, 74, 79, 1, 2000, 9, AgeRating.ALL_AGES),
      SeedSpec("The Golden Briefcase", "Pick one of twelve locked suitcases while the studio groans.", ProgrammeGenre.GAME_SHOW, 1994, 78, 85, 1, 2800, 7, AgeRating.ALL_AGES),
      SeedSpec("Slime & Seek", "Kids answer pop quizzes under suspended buckets of green goo.", ProgrammeGenre.GAME_SHOW, 1992, 70, 83, 1, 2100, 8, AgeRating.ALL_AGES),
      SeedSpec("Couple's Appliance Showdown", "Newlyweds bet on whether their spouse knows their favorite pizza.", ProgrammeGenre.GAME_SHOW, 1989, 71, 77, 1, 1800, 9, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Brainiac Blitz", "University teams race buzzers on math, history, and 90s pop.", ProgrammeGenre.GAME_SHOW, 1993, 83, 74, 1, 2200, 8, AgeRating.ALL_AGES),
      SeedSpec("Midnight Bingo Bonanza", "Live studio cards and flashing neon balls for night-owls.", ProgrammeGenre.GAME_SHOW, 1991, 61, 69, 1, 1300, 10, AgeRating.ALL_AGES),
      SeedSpec("Price Tag Panic", "Guess the retail price of a fax machine within ten dollars!", ProgrammeGenre.GAME_SHOW, 1994, 77, 87, 1, 2700, 8, AgeRating.ALL_AGES),
      SeedSpec("Celebrity Pictionary Clash", "B-list sitcom stars frantically sketch obscure idioms.", ProgrammeGenre.GAME_SHOW, 1992, 73, 80, 1, 2100, 8, AgeRating.ALL_AGES),

      // --- SPORTS (10) ---
      SeedSpec("Friday Night Slam Basketball", "Hardwood dunks, buzzer beaters, and deafening arena organs.", ProgrammeGenre.SPORTS, 1995, 86, 91, 2, 7200, 4, AgeRating.ALL_AGES),
      SeedSpec("Sunday Pro Gridiron Live", "Two-hour mud-and-turf rivalry clash under stadium lights.", ProgrammeGenre.SPORTS, 1995, 89, 94, 2, 8900, 3, AgeRating.ALL_AGES),
      SeedSpec("Neon Wrestling Bash", "Spandex, folding chairs, and dramatic microphone promos.", ProgrammeGenre.SPORTS, 1994, 68, 88, 2, 4600, 5, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Euro Cup Soccer Highlights", "Slow-motion bicycle kicks and roaring stadium chants.", ProgrammeGenre.SPORTS, 1995, 84, 83, 1, 3400, 6, AgeRating.ALL_AGES),
      SeedSpec("Extreme Rollerblade Derby", "High-speed banked-track collisions and neon elbow pads.", ProgrammeGenre.SPORTS, 1994, 65, 76, 1, 2100, 7, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Grand Slam Tennis Classic", "Baseline rallies, wooden rackets, and polite applause.", ProgrammeGenre.SPORTS, 1992, 82, 74, 2, 4200, 5, AgeRating.ALL_AGES),
      SeedSpec("Midnight Boxing Showcase", "Ten rounds of heavyweights under smoky arena spotlights.", ProgrammeGenre.SPORTS, 1993, 79, 82, 2, 5100, 4, AgeRating.TEEN_14),
      SeedSpec("Motorcross Mudfest", "Two-stroke dirt bikes launch off massive clay ramps.", ProgrammeGenre.SPORTS, 1994, 72, 79, 1, 2400, 6, AgeRating.ALL_AGES),
      SeedSpec("Pro Bowling Tour Finals", "Whisper-quiet commentary and dramatic 7-10 split spares.", ProgrammeGenre.SPORTS, 1991, 70, 67, 1, 1500, 8, AgeRating.ALL_AGES),
      SeedSpec("Turbo Rally Highlights", "Muddy forest hairpins and roaring turbochargers.", ProgrammeGenre.SPORTS, 1995, 80, 78, 1, 2600, 6, AgeRating.ALL_AGES),

      // --- INEXPENSIVE FILLER (8) ---
      SeedSpec("Bargain Juice Extractor Hour", "Amazing infomercial! Turns whole pineapples into mystery foam!", ProgrammeGenre.FILLER, 1994, 34, 36, 1, 450, 20, AgeRating.ALL_AGES),
      SeedSpec("Smooth Jazz & Fireplace", "Crackling oak logs and soothing saxophone loops for insomniacs.", ProgrammeGenre.FILLER, 1991, 48, 42, 1, 500, 25, AgeRating.ALL_AGES),
      SeedSpec("Used Car Lot Extravaganza", "Shouting dealer in a plaid suit slashes sedan prices!", ProgrammeGenre.FILLER, 1995, 30, 34, 1, 350, 25, AgeRating.ALL_AGES),
      SeedSpec("Public Domain Polka Hour", "Accordion classics recorded live in a 1973 Moose Lodge.", ProgrammeGenre.FILLER, 1973, 42, 38, 1, 400, 30, AgeRating.ALL_AGES),
      SeedSpec("Late Night Psychic Hotline", "Mystic Madame Zara reads tarot cards via 1-900 telephone.", ProgrammeGenre.FILLER, 1993, 35, 44, 1, 550, 20, AgeRating.PARENTAL_GUIDANCE),
      SeedSpec("Ab-Crunch Master 3000", "Spandex fitness gurus promise six-pack abs in four minutes.", ProgrammeGenre.FILLER, 1994, 38, 41, 1, 480, 22, AgeRating.ALL_AGES),
      SeedSpec("Scenic Train Ride (No Audio)", "Static camera mounted on a slow freight train through Nebraska.", ProgrammeGenre.FILLER, 1988, 50, 35, 1, 420, 30, AgeRating.ALL_AGES),
      SeedSpec("Collectible Porcelain Plates", "Limited-edition Elvis and puppy plates—call operators now!", ProgrammeGenre.FILLER, 1992, 32, 33, 1, 380, 25, AgeRating.ALL_AGES),
    )

    specs.mapIndexed { idx, s ->
      Programme(
        id = "prog_%03d".format(idx + 1),
        title = s.title,
        description = s.desc,
        genre = s.genre,
        productionYear = s.year,
        quality = s.quality,
        popularity = s.popularity,
        durationHours = s.duration,
        purchasePrice = s.price,
        demographicAppeal = demoAppeal(s.genre, s.quality, s.age),
        remainingRights = s.rights,
        maxRights = s.rights,
        ageRating = s.age,
        repetitionFatigue = 0,
      )
    }
  }

  fun starterArchive(): List<Programme> {
    // Give the player a balanced starter archive of 9 programmes so they can immediately schedule!
    val starterIds = setOf(
      "prog_003", // Grandma's Kung-Fu Bakery (2h Movie)
      "prog_009", // The Cassette Conspiracy (2h Movie)
      "prog_027", // Starship Odyssey 7 (1h Series)
      "prog_043", // Apartment 4B (1h Sitcom)
      "prog_045", // Hardware Store Blues (1h Sitcom)
      "prog_059", // Mega Robo-Badgers (1h Cartoon)
      "prog_074", // How VHS Changed America (1h Doc)
      "prog_087", // Spin the Cash Wheel! (1h Game Show)
      "prog_109", // Bargain Juice Extractor Hour (1h Filler, 20 runs)
      "prog_110", // Smooth Jazz & Fireplace (1h Filler, 25 runs)
    )
    return allProgrammes.filter { it.id in starterIds }
  }
}

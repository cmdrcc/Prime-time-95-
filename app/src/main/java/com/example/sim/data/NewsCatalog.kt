package com.example.sim.data

import com.example.sim.model.DemographicGroup
import com.example.sim.model.NewsStory
import com.example.sim.model.ProgrammeGenre

object NewsCatalog {

  val seedStories: List<NewsStory> by lazy {
    listOf(
      NewsStory("news_01", "Mayor's Giant Pothole Eating Sedans", "City Hall blames 'unprecedented Tuesday moisture' as commuters lose hubcaps.", "Local Politics", 78, 95, 84, 1400, ProgrammeGenre.NEWS, DemographicGroup.WORKING_ADULTS, 18),
      NewsStory("news_02", "CRT Monitor Price War Hits Mall", "Electronics chains slash 17-inch beige monitors by $40 until Sunday.", "Tech & Economy", 72, 92, 79, 1200, ProgrammeGenre.DOCUMENTARY, DemographicGroup.YOUNG_ADULTS, 15),
      NewsStory("news_03", "Boy Band 'Stereo Hearts' Arrives!", "Teen crowds block Terminal B awaiting matching denim jackets.", "Pop Culture", 85, 96, 92, 1900, ProgrammeGenre.SITCOM, DemographicGroup.TEENS, 22),
      NewsStory("news_04", "Bright Comet Visible Over Bay", "Amateur astronomers crowd hillsides for once-in-a-decade sky show.", "Science", 88, 94, 86, 2000, ProgrammeGenre.DOCUMENTARY, DemographicGroup.OLDER_ADULTS, 20),
      NewsStory("news_05", "VHS Tape Shortage Sparks Panic", "Blank T-120 cassettes sell out before Sunday's big sports final.", "Media", 68, 90, 76, 1000, ProgrammeGenre.MOVIE, DemographicGroup.YOUNG_ADULTS, 16),
      NewsStory("news_06", "Mystery Bear Visits Drive-Thru", "Black bear politely orders two apple pies and trots back to woods.", "Oddities", 64, 98, 88, 900, ProgrammeGenre.CARTOON, DemographicGroup.CHILDREN, 14),
      NewsStory("news_07", "Underdog Strikers Reach Cup Semi", "Local soccer club stuns defending champs in penalty shootout.", "Sports", 90, 95, 91, 2200, ProgrammeGenre.SPORTS, DemographicGroup.YOUNG_ADULTS, 25),
      NewsStory("news_08", "Schools Ban Flashing Sneakers", "Principals claim glowing heels distract third-period spelling bees.", "Local", 62, 91, 80, 850, ProgrammeGenre.CARTOON, DemographicGroup.CHILDREN, 15),
      NewsStory("news_09", "Dial-Up Surge Strains Phone Lines", "Evening modem chatter causes busy signals across Northside.", "Technology", 76, 90, 82, 1350, ProgrammeGenre.SERIES, DemographicGroup.YOUNG_ADULTS, 16),
      NewsStory("news_10", "Record Heatwave Forecast This Week", "Meteorologists advise staying indoors near oscillating fans.", "Weather", 82, 97, 89, 1500, null, null, 18),
      NewsStory("news_11", "Plush Toy 'Fuzzy Glider' Craze", "Parents queue at 5 AM outside MegaMart for collectible critters.", "Consumer", 74, 93, 85, 1300, ProgrammeGenre.CARTOON, DemographicGroup.CHILDREN, 18),
      NewsStory("news_12", "City Transit Strike Looms Friday", "Bus drivers and Transit Authority hold marathon midnight talks.", "Metro", 87, 94, 83, 1800, ProgrammeGenre.NEWS, DemographicGroup.WORKING_ADULTS, 20),
      NewsStory("news_13", "Secret 1960s Time Capsule Found", "Construction crew unearths sealed brass cylinder under Town Square.", "History", 71, 89, 77, 1100, ProgrammeGenre.DOCUMENTARY, DemographicGroup.OLDER_ADULTS, 17),
      NewsStory("news_14", "Rival Network Suffers Dead Air", "A raccoon chewed an outside transmitter cable for 14 minutes.", "Media Gossip", 66, 96, 84, 950, ProgrammeGenre.GAME_SHOW, null, 14),
      NewsStory("news_15", "New 32-Bit Console Sells Out", "Gamers camp outside toy shops for polygon-pushing launch.", "Gaming", 80, 95, 87, 1600, ProgrammeGenre.MOVIE, DemographicGroup.TEENS, 20),
      NewsStory("news_16", "Regional Highway Toll Hiked", "Commuters furious over 25-cent increase at River Bridge.", "Economy", 75, 92, 81, 1250, ProgrammeGenre.NEWS, DemographicGroup.WORKING_ADULTS, 16),
      NewsStory("news_17", "Legendary Film Star Visits City", "Classic noir actor spotted eating fries at Lou's Diner.", "Entertainment", 79, 94, 86, 1550, ProgrammeGenre.MOVIE, DemographicGroup.OLDER_ADULTS, 19),
      NewsStory("news_18", "Heavy Rainstorm Warning Tonight", "Gusts and drizzle expected to keep viewers glued to their sofas.", "Weather", 84, 96, 85, 1450, null, null, 20),
      NewsStory("news_19", "Bingo Hall Jackpot Hits $50,000", "Retirees pack St. Martin's hall for record Friday showdown.", "Community", 65, 90, 74, 800, ProgrammeGenre.GAME_SHOW, DemographicGroup.OLDER_ADULTS, 16),
      NewsStory("news_20", "Rollerblade Club Sets Speed Mark", "Neon-clad skaters clock 41 mph down Beacon Hill Boulevard.", "Youth", 67, 93, 78, 950, ProgrammeGenre.SPORTS, DemographicGroup.TEENS, 15),
      NewsStory("news_21", "Downtown Bakery Wins Pie Crown", "Cherry lattice recipe beats 400 rivals at State Fair.", "Lifestyle", 58, 88, 72, 700, ProgrammeGenre.SITCOM, DemographicGroup.OLDER_ADULTS, 12),
      NewsStory("news_22", "UFO Lights Filmed Over Quarry", "Shaky VHS footage shows three hovering amber triangles.", "Mystery", 83, 95, 91, 1750, ProgrammeGenre.SERIES, DemographicGroup.NIGHT_OWLS, 22),
      NewsStory("news_23", "Central Bank Holds Rates Steady", "Mortgage shoppers breathe sigh of relief ahead of spring.", "Finance", 73, 87, 70, 1150, ProgrammeGenre.NEWS, DemographicGroup.WORKING_ADULTS, 14),
      NewsStory("news_24", "Museum Opens Lost Dino Exhibit", "Sixty-foot fossil skeleton draws record weekend school buses.", "Culture", 77, 91, 82, 1300, ProgrammeGenre.DOCUMENTARY, DemographicGroup.CHILDREN, 17),
    )
  }
}

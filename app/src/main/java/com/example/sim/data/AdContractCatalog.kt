package com.example.sim.data

import com.example.sim.model.AdContract
import com.example.sim.model.ContractDifficulty
import com.example.sim.model.DemographicGroup

object AdContractCatalog {

  val allContracts: List<AdContract> by lazy {
    listOf(
      // --- LOCAL / EASY (16 contracts, minViewers 14,000 - 38,000: always achievable for struggling stations!) ---
      AdContract("ad_01", "Bob's Muffler & Brake", "Squeak-Free Guarantee", "If it rattles, Bob battles!", ContractDifficulty.LOCAL, 14000, 2, 0, 72, 72, 3400, 600, null),
      AdContract("ad_02", "Pizza Barn Express", "30-Minute Pepperoni", "Hot cheese at dial-up speed!", ContractDifficulty.LOCAL, 16000, 2, 0, 72, 72, 3800, 700, null),
      AdContract("ad_03", "Laser Video Rental", "Be Kind, Rewind!", "99-cent Tuesday VHS specials!", ContractDifficulty.LOCAL, 18000, 3, 0, 96, 96, 5200, 900, null),
      AdContract("ad_04", "Sunny Laundromat", "Quarter Wash & Dry", "Extra spin cycle, zero excuses.", ContractDifficulty.LOCAL, 15000, 2, 0, 72, 72, 3300, 500, null),
      AdContract("ad_05", "Al's Carpet Warehouse", "Shag & Berber Blowout", "Wall-to-wall savings since 1982.", ContractDifficulty.LOCAL, 20000, 3, 0, 96, 96, 5600, 950, DemographicGroup.WORKING_ADULTS),
      AdContract("ad_06", "Dr. Molar Family Dental", "Painless Checkups", "Free neon toothbrush every visit!", ContractDifficulty.LOCAL, 17000, 2, 0, 72, 72, 4000, 650, null),
      AdContract("ad_07", "Retro Arcade Palace", "25-Cent Token Mania", "Beat the high score on Street Brawl!", ContractDifficulty.LOCAL, 19000, 2, 0, 72, 72, 4300, 750, DemographicGroup.TEENS),
      AdContract("ad_08", "Taco Volcano", "99c Lava Burrito", "Open til 2 AM for night owls!", ContractDifficulty.LOCAL, 16000, 2, 0, 72, 72, 3900, 600, null),
      AdContract("ad_09", "Maple Leaf Pharmacy", "Vitamin C & Reading Glasses", "Friendly neighborhood apothecary.", ContractDifficulty.LOCAL, 21000, 3, 0, 96, 96, 5800, 900, DemographicGroup.OLDER_ADULTS),
      AdContract("ad_10", "Crunchy Puffs Cereal", "Free Sticker Inside!", "Part of a neon breakfast.", ContractDifficulty.LOCAL, 22000, 2, 0, 72, 72, 4900, 800, DemographicGroup.CHILDREN),
      AdContract("ad_11", "Metro Tire Center", "4-Wheel Alignment", "Grip the rain-slicked highway.", ContractDifficulty.LOCAL, 24000, 3, 0, 96, 96, 6200, 1100, null),
      AdContract("ad_12", "Beige PC World", "486DX2 Upgrade Kits", "Double your clock speed to 66MHz!", ContractDifficulty.LOCAL, 25000, 3, 0, 96, 96, 6800, 1200, DemographicGroup.YOUNG_ADULTS),
      AdContract("ad_13", "Kiddie Kingdom Toys", "Action Figurines", "Collect all 12 Turbo Badgers!", ContractDifficulty.LOCAL, 24000, 3, 0, 96, 96, 6400, 1100, DemographicGroup.CHILDREN),
      AdContract("ad_14", "Golden Wok Buffet", "All-You-Can-Eat Noodles", "Bring the whole bowling league.", ContractDifficulty.LOCAL, 20000, 2, 0, 72, 72, 4500, 750, null),
      AdContract("ad_15", "QuickPrint Fax & Copy", "24-Hour Resume Service", "Crisp thermal fax paper in stock.", ContractDifficulty.LOCAL, 23000, 3, 0, 96, 96, 5900, 950, null),
      AdContract("ad_16", "Donut Galaxy", "Midnight Glaze Special", "Fresh out of the fryer at 11 PM.", ContractDifficulty.LOCAL, 15000, 2, 0, 72, 72, 3600, 600, null),

      // --- REGIONAL / MEDIUM (14 contracts, minViewers 42,000 - 78,000) ---
      AdContract("ad_17", "FizzPop Cola", "Extreme Citrus Blast", "Quench your thirst in 16-bit!", ContractDifficulty.REGIONAL, 45000, 3, 0, 96, 96, 9800, 1900, DemographicGroup.TEENS),
      AdContract("ad_18", "Bumper2Bumper Auto", "0% APR Minivan Lease", "Room for soccer gear & dogs.", ContractDifficulty.REGIONAL, 52000, 4, 0, 120, 120, 13400, 2600, DemographicGroup.WORKING_ADULTS),
      AdContract("ad_19", "SoundWave Stereos", "5-Disc CD Changers", "Shake the floorboards legally.", ContractDifficulty.REGIONAL, 48000, 3, 0, 96, 96, 10600, 2100, DemographicGroup.YOUNG_ADULTS),
      AdContract("ad_20", "Skyline Airlines", "Weekend Coastal Fares", "Fly nonstop with complimentary peanuts.", ContractDifficulty.REGIONAL, 60000, 4, 0, 120, 120, 15200, 3000, null),
      AdContract("ad_21", "TurboMax Sneakers", "Pump-Up High Tops", "Jump higher than your neighbor.", ContractDifficulty.REGIONAL, 55000, 3, 0, 96, 96, 12200, 2400, DemographicGroup.TEENS),
      AdContract("ad_22", "First Regional Bank", "6% Fixed Home Equity", "Build the deck you deserve.", ContractDifficulty.REGIONAL, 64000, 4, 0, 120, 120, 16500, 3200, DemographicGroup.WORKING_ADULTS),
      AdContract("ad_23", "ChocoCrunch Bars", "Double Nougat Fury", "Fuel for late-night studying.", ContractDifficulty.REGIONAL, 42000, 3, 0, 96, 96, 9200, 1800, null),
      AdContract("ad_24", "ComfyRest Mattresses", "No-Flip Orthopedic Foam", "Wake up without the creaks.", ContractDifficulty.REGIONAL, 58000, 4, 0, 120, 120, 14600, 2800, DemographicGroup.OLDER_ADULTS),
      AdContract("ad_25", "HyperLink ISP", "Unlimited 28.8k Dial-Up", "Surf the Web without busy signals!", ContractDifficulty.REGIONAL, 68000, 4, 0, 120, 120, 17800, 3500, DemographicGroup.YOUNG_ADULTS),
      AdContract("ad_26", "MegaMart Supercenter", "Back-to-School Savings", "Trapper binders and cassette Walkmans.", ContractDifficulty.REGIONAL, 72000, 4, 0, 120, 120, 18800, 3700, null),
      AdContract("ad_27", "FrostyBite Ice Cream", "Tubs of Cookie Swirl", "A pint is never enough.", ContractDifficulty.REGIONAL, 50000, 3, 0, 96, 96, 11200, 2200, DemographicGroup.CHILDREN),
      AdContract("ad_28", "Precision Watch Co.", "Waterproof Digital Chrono", "Built-in stopwatch & calculator!", ContractDifficulty.REGIONAL, 62000, 3, 0, 96, 96, 13800, 2700, null),
      AdContract("ad_29", "Sunbelt Insurance", "Multi-Car Discount", "One call saves 15 minutes.", ContractDifficulty.REGIONAL, 78000, 4, 0, 120, 120, 20500, 4000, DemographicGroup.WORKING_ADULTS),
      AdContract("ad_30", "RoastMaster Coffee", "French Vanilla Instant", "Smooth mornings in 15 seconds.", ContractDifficulty.REGIONAL, 54000, 3, 0, 96, 96, 11800, 2300, null),

      // --- NATIONAL / HARD (12 contracts, minViewers 75,000 - 105,000) ---
      AdContract("ad_31", "ZetaStation 32-Bit", "Next-Gen Polygon Console", "3D worlds on your living room CRT!", ContractDifficulty.NATIONAL, 76000, 4, 0, 120, 120, 18500, 5400, DemographicGroup.TEENS),
      AdContract("ad_32", "Apex Motors", "1995 V6 Sports Coupe", "0 to 60 before the light turns.", ContractDifficulty.NATIONAL, 84000, 4, 0, 120, 120, 21000, 6200, DemographicGroup.YOUNG_ADULTS),
      AdContract("ad_33", "ClearVoice Cellular", "Sleek Flip-Phone Plan", "Only 85 cents a minute after 9 PM!", ContractDifficulty.NATIONAL, 92000, 4, 0, 120, 120, 22500, 6800, DemographicGroup.WORKING_ADULTS),
      AdContract("ad_34", "OmniSoft Office 95", "32-Bit Spreadsheet Magic", "Make pie charts in seconds!", ContractDifficulty.NATIONAL, 82000, 4, 0, 120, 120, 19800, 5800, DemographicGroup.WORKING_ADULTS),
      AdContract("ad_35", "Glacier Light Beer", "Cold-Filtered Mountain Taste", "Official sponsor of Friday sports.", ContractDifficulty.NATIONAL, 100000, 5, 0, 144, 144, 25000, 7600, DemographicGroup.YOUNG_ADULTS),
      AdContract("ad_36", "Starlight Vacations", "7-Day Caribbean Cruise", "All-inclusive shuffleboard & buffets.", ContractDifficulty.NATIONAL, 78000, 4, 0, 120, 120, 19200, 5600, DemographicGroup.OLDER_ADULTS),
      AdContract("ad_37", "VoltMax Batteries", "Long-Life Walkman Power", "Keep spinning cassettes all weekend.", ContractDifficulty.NATIONAL, 75000, 4, 0, 120, 120, 17500, 5000, null),
      AdContract("ad_38", "Krypton Energy Drink", "Neon Lemon Surge", "Zero chill, maximum extreme!", ContractDifficulty.NATIONAL, 88000, 4, 0, 120, 120, 21800, 6400, DemographicGroup.TEENS),
      AdContract("ad_39", "Heritage Credit Card", "2% Cashback Everywhere", "Don't leave the mall without it.", ContractDifficulty.NATIONAL, 105000, 5, 0, 144, 144, 26500, 8200, null),
      AdContract("ad_40", "WonderToy Mega-Set", "Holiday Castle Playset", "Batteries sold separately.", ContractDifficulty.NATIONAL, 78000, 4, 0, 120, 120, 19000, 5500, DemographicGroup.CHILDREN),
      AdContract("ad_41", "OptiView Camcorders", "VHS-C SteadyZoom", "Capture every wobbly family picnic!", ContractDifficulty.NATIONAL, 95000, 4, 0, 120, 120, 23500, 7000, null),
      AdContract("ad_42", "Titan Cordless Drills", "18-Volt Contractor Kit", "Built tough for weekend decks.", ContractDifficulty.NATIONAL, 102000, 4, 0, 120, 120, 24500, 7400, DemographicGroup.WORKING_ADULTS),

      // --- BLOCKBUSTER / PREMIUM (6 contracts, minViewers 112,000 - 145,000) ---
      AdContract("ad_43", "MacroHard Windows '95", "Start Me Up! OS Launch", "The computing event of the decade.", ContractDifficulty.BLOCKBUSTER, 118000, 5, 0, 144, 144, 32000, 11500, null),
      AdContract("ad_44", "UltraCola World Tour", "Live Stadium Concert Series", "Refreshing the entire planet.", ContractDifficulty.BLOCKBUSTER, 132000, 5, 0, 144, 144, 36000, 13000, DemographicGroup.YOUNG_ADULTS),
      AdContract("ad_45", "Vanguard Luxury SUV", "Conquer Concrete & Mud", "Leather seats and 6-CD changer.", ContractDifficulty.BLOCKBUSTER, 124000, 5, 0, 144, 144, 33500, 12000, DemographicGroup.WORKING_ADULTS),
      AdContract("ad_46", "CinemaMax Summer", "Blockbuster Ticket Pass", "Experience stereo surround sound!", ContractDifficulty.BLOCKBUSTER, 112000, 4, 0, 120, 120, 29500, 10200, null),
      AdContract("ad_47", "Championship League", "Official Pro Jersey Drop", "Wear the colors of champions.", ContractDifficulty.BLOCKBUSTER, 138000, 5, 0, 144, 144, 38500, 14000, null),
      AdContract("ad_48", "Galaxy Telecom", "Nationwide Fiber Optic", "Connecting coast to coast in 1995.", ContractDifficulty.BLOCKBUSTER, 145000, 5, 0, 168, 168, 41500, 15500, null),
    )
  }
}

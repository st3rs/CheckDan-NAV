package com.example.data.model

/**
 * Bundled regional vector road corridors, regional checkpoint snapshots, and multi-region
 * route presets that get persisted into Room when a user downloads a regional offline map pack.
 */
object RegionalMapPacksData {

    fun regionIdForProvince(province: String): String = when (province.trim()) {
        "กรุงเทพมหานคร", "นนทบุรี", "ปทุมธานี", "สมุทรปราการ" -> "bkk_metro"
        "เชียงใหม่", "ลำพูน", "เชียงราย", "แม่ฮ่องสอน" -> "north_cm"
        "ชลบุรี", "ระยอง", "จันทบุรี" -> "east_pattaya"
        "นครราชสีมา", "ขอนแก่น", "อุดรธานี" -> "isan_khonkaen"
        "ภูเก็ต", "พังงา", "กระบี่", "สุราษฎร์ธานี" -> "south_phuket"
        "กาญจนบุรี", "ราชบุรี", "เพชรบุรี" -> "west_kanchanaburi"
        else -> "bkk_metro"
    }

    val regionalCorridorsByRegion: Map<String, List<RoadCorridor>> = mapOf(
        "bkk_metro" to listOf(
            RoadCorridor(
                id = "bkk_rama9",
                regionId = "bkk_metro",
                nameTh = "ถนนพระราม 9",
                province = "กรุงเทพมหานคร",
                trafficLevel = TrafficLevel.HEAVY,
                avgSpeedKmh = 22,
                points = listOf(
                    LatLngPoint(13.7582, 100.5655),
                    LatLngPoint(13.7550, 100.5760),
                    LatLngPoint(13.7518, 100.5920),
                    LatLngPoint(13.7480, 100.6150),
                    LatLngPoint(13.7435, 100.6420)
                )
            ),
            RoadCorridor(
                id = "bkk_phetchaburi",
                regionId = "bkk_metro",
                nameTh = "ถนนเพชรบุรีตัดใหม่ (ทางเลี่ยง)",
                province = "กรุงเทพมหานคร",
                trafficLevel = TrafficLevel.CLEAR,
                avgSpeedKmh = 56,
                points = listOf(
                    LatLngPoint(13.7512, 100.5410),
                    LatLngPoint(13.7478, 100.5640),
                    LatLngPoint(13.7445, 100.5850),
                    LatLngPoint(13.7418, 100.6060),
                    LatLngPoint(13.7395, 100.6350)
                )
            ),
            RoadCorridor(
                id = "bkk_sukhumvit",
                regionId = "bkk_metro",
                nameTh = "ถนนสุขุมวิท",
                province = "กรุงเทพมหานคร",
                trafficLevel = TrafficLevel.MODERATE,
                avgSpeedKmh = 34,
                points = listOf(
                    LatLngPoint(13.7450, 100.5340),
                    LatLngPoint(13.7375, 100.5605),
                    LatLngPoint(13.7295, 100.5785),
                    LatLngPoint(13.7195, 100.5940),
                    LatLngPoint(13.7055, 100.6015)
                )
            ),
            RoadCorridor(
                id = "bkk_ratchada",
                regionId = "bkk_metro",
                nameTh = "ถนนรัชดาภิเษก",
                province = "กรุงเทพมหานคร",
                trafficLevel = TrafficLevel.MODERATE,
                avgSpeedKmh = 31,
                points = listOf(
                    LatLngPoint(13.8065, 100.5745),
                    LatLngPoint(13.7885, 100.5740),
                    LatLngPoint(13.7670, 100.5700),
                    LatLngPoint(13.7550, 100.5660),
                    LatLngPoint(13.7375, 100.5605)
                )
            ),
            RoadCorridor(
                id = "bkk_vibhavadi",
                regionId = "bkk_metro",
                nameTh = "ทางด่วนศรีรัช / วิภาวดีรังสิต",
                province = "กรุงเทพมหานคร",
                trafficLevel = TrafficLevel.CLEAR,
                avgSpeedKmh = 68,
                points = listOf(
                    LatLngPoint(13.8160, 100.5585),
                    LatLngPoint(13.7920, 100.5565),
                    LatLngPoint(13.7690, 100.5480),
                    LatLngPoint(13.7570, 100.5380),
                    LatLngPoint(13.7360, 100.5250)
                )
            ),
            RoadCorridor(
                id = "bkk_latphrao",
                regionId = "bkk_metro",
                nameTh = "ถนนลาดพร้าว - ประดิษฐ์มนูธรรม",
                province = "กรุงเทพมหานคร",
                trafficLevel = TrafficLevel.HEAVY,
                avgSpeedKmh = 20,
                points = listOf(
                    LatLngPoint(13.8130, 100.5610),
                    LatLngPoint(13.8020, 100.5840),
                    LatLngPoint(13.7880, 100.6060),
                    LatLngPoint(13.7720, 100.6250),
                    LatLngPoint(13.7580, 100.6380)
                )
            )
        ),
        "north_cm" to listOf(
            RoadCorridor(
                id = "north_hwy107",
                regionId = "north_cm",
                nameTh = "ทางหลวง 107 เชียงใหม่-แม่ริม",
                province = "เชียงใหม่",
                trafficLevel = TrafficLevel.MODERATE,
                avgSpeedKmh = 44,
                points = listOf(
                    LatLngPoint(18.7877, 98.9931),
                    LatLngPoint(18.8420, 98.9720),
                    LatLngPoint(18.9120, 98.9430),
                    LatLngPoint(18.9520, 98.9380)
                )
            ),
            RoadCorridor(
                id = "north_canal121",
                regionId = "north_cm",
                nameTh = "ถนนคันคลองชลประทาน (ทล.121)",
                province = "เชียงใหม่",
                trafficLevel = TrafficLevel.CLEAR,
                avgSpeedKmh = 64,
                points = listOf(
                    LatLngPoint(18.7890, 98.9610),
                    LatLngPoint(18.8310, 98.9520),
                    LatLngPoint(18.8750, 98.9480),
                    LatLngPoint(18.9180, 98.9210)
                )
            ),
            RoadCorridor(
                id = "north_hwy1096",
                regionId = "north_cm",
                nameTh = "ทล.1096 แม่ริม-สะเมิง (ขึ้นม่อนแจ่ม)",
                province = "เชียงใหม่",
                trafficLevel = TrafficLevel.CLEAR,
                avgSpeedKmh = 42,
                points = listOf(
                    LatLngPoint(18.9120, 98.9430),
                    LatLngPoint(18.9210, 98.8850),
                    LatLngPoint(18.9360, 98.8230)
                )
            )
        ),
        "east_pattaya" to listOf(
            RoadCorridor(
                id = "east_motorway7",
                regionId = "east_pattaya",
                nameTh = "มอเตอร์เวย์สาย 7 (ชลบุรี-พัทยา)",
                province = "ชลบุรี",
                trafficLevel = TrafficLevel.CLEAR,
                avgSpeedKmh = 92,
                points = listOf(
                    LatLngPoint(13.3410, 100.9920),
                    LatLngPoint(13.2180, 101.0050),
                    LatLngPoint(13.0950, 100.9980),
                    LatLngPoint(12.9420, 100.9410)
                )
            ),
            RoadCorridor(
                id = "east_sukhumvit3",
                regionId = "east_pattaya",
                nameTh = "ถนนสุขุมวิท (ทล.3 ศรีราชา-แหลมฉบัง)",
                province = "ชลบุรี",
                trafficLevel = TrafficLevel.HEAVY,
                avgSpeedKmh = 28,
                points = listOf(
                    LatLngPoint(13.3560, 100.9820),
                    LatLngPoint(13.1710, 100.9310),
                    LatLngPoint(13.0810, 100.9160),
                    LatLngPoint(12.9360, 100.8960)
                )
            )
        ),
        "isan_khonkaen" to listOf(
            RoadCorridor(
                id = "isan_mittraphap",
                regionId = "isan_khonkaen",
                nameTh = "ถนนมิตรภาพ (ทล.2 โคราช-ขอนแก่น)",
                province = "ขอนแก่น",
                trafficLevel = TrafficLevel.MODERATE,
                avgSpeedKmh = 68,
                points = listOf(
                    LatLngPoint(16.2980, 102.7710),
                    LatLngPoint(16.3650, 102.8010),
                    LatLngPoint(16.4322, 102.8236),
                    LatLngPoint(16.4950, 102.8420)
                )
            ),
            RoadCorridor(
                id = "isan_kk_bypass",
                regionId = "isan_khonkaen",
                nameTh = "ทางเลี่ยงเมืองขอนแก่น (ทล.230)",
                province = "ขอนแก่น",
                trafficLevel = TrafficLevel.CLEAR,
                avgSpeedKmh = 84,
                points = listOf(
                    LatLngPoint(16.3080, 102.7780),
                    LatLngPoint(16.3820, 102.7420),
                    LatLngPoint(16.4620, 102.7780),
                    LatLngPoint(16.4950, 102.8420)
                )
            )
        ),
        "south_phuket" to listOf(
            RoadCorridor(
                id = "south_thepkrasattri",
                regionId = "south_phuket",
                nameTh = "ถนนเทพกระษัตรี (ทล.402)",
                province = "ภูเก็ต",
                trafficLevel = TrafficLevel.HEAVY,
                avgSpeedKmh = 26,
                points = listOf(
                    LatLngPoint(8.1110, 98.3380),
                    LatLngPoint(8.0240, 98.3350),
                    LatLngPoint(7.9420, 98.3680),
                    LatLngPoint(7.8804, 98.3923)
                )
            ),
            RoadCorridor(
                id = "south_kathu_bypass",
                regionId = "south_phuket",
                nameTh = "ถนนเฉลิมพระเกียรติ ร.9 - กะทู้ (ทางเลี่ยง)",
                province = "ภูเก็ต",
                trafficLevel = TrafficLevel.CLEAR,
                avgSpeedKmh = 54,
                points = listOf(
                    LatLngPoint(8.0240, 98.3350),
                    LatLngPoint(7.9450, 98.3420),
                    LatLngPoint(7.9020, 98.3480),
                    LatLngPoint(7.8804, 98.3923)
                )
            )
        ),
        "west_kanchanaburi" to listOf(
            RoadCorridor(
                id = "west_hwy323",
                regionId = "west_kanchanaburi",
                nameTh = "ทางหลวง 323 กาญจนบุรี-ไทรโยค-ทองผาภูมิ",
                province = "กาญจนบุรี",
                trafficLevel = TrafficLevel.CLEAR,
                avgSpeedKmh = 62,
                points = listOf(
                    LatLngPoint(14.0228, 99.5328),
                    LatLngPoint(14.1220, 99.3810),
                    LatLngPoint(14.2340, 99.1850),
                    LatLngPoint(14.3420, 98.9820)
                )
            ),
            RoadCorridor(
                id = "west_hwy3199",
                regionId = "west_kanchanaburi",
                nameTh = "ทล.3199 เลียบเขื่อนศรีนครินทร์ (จุดอับสัญญาณ)",
                province = "กาญจนบุรี",
                trafficLevel = TrafficLevel.CLEAR,
                avgSpeedKmh = 58,
                points = listOf(
                    LatLngPoint(14.0228, 99.5328),
                    LatLngPoint(14.1420, 99.4520),
                    LatLngPoint(14.2580, 99.3120),
                    LatLngPoint(14.3420, 98.9820)
                )
            )
        )
    )

    val regionalPackCheckpoints: Map<String, List<CheckpointAlert>> = mapOf(
        "east_pattaya" to listOf(
            CheckpointAlert(
                id = "pack_cp_chonburi_hwy3",
                reporterId = "checkdan_pack",
                reporterName = "CheckDan ภาคตะวันออก",
                title = "ด่านตรวจความเร็วและวินัยจราจร ศรีราชา",
                roadName = "ถนนสุขุมวิท (ทล.3) หน้าอ่าวอุดม",
                province = "ชลบุรี",
                category = CheckpointCategory.SPEED_TRAP.name,
                severity = AlertSeverity.MEDIUM.name,
                source = AlertSource.CHECKDAN_COMMUNITY.name,
                lat = 13.1180,
                lng = 100.9220,
                confirmCount = 8L,
                description = "จุดตรวจจับความเร็วและรถบรรทุกช่วงอ่าวอุดม-แหลมฉบัง",
                detourHint = "ขึ้นมอเตอร์เวย์สาย 7 เลี่ยงถนนสุขุมวิทสายเก่า"
            )
        ),
        "isan_khonkaen" to listOf(
            CheckpointAlert(
                id = "pack_cp_khonkaen_mittraphap",
                reporterId = "checkdan_pack",
                reporterName = "CheckDan ภาคอีสาน",
                title = "ด่านตรวจทางหลวง ถนนมิตรภาพ กม.330",
                roadName = "ถนนมิตรภาพ ขาเข้าตัวเมืองขอนแก่น",
                province = "ขอนแก่น",
                category = CheckpointCategory.TRAFFIC_LAW.name,
                severity = AlertSeverity.MEDIUM.name,
                source = AlertSource.CHECKDAN_COMMUNITY.name,
                lat = 16.3650,
                lng = 102.8010,
                confirmCount = 10L,
                description = "ตรวจเอกสารและกวดขันความเร็วขาเข้าเมืองขอนแก่น",
                detourHint = "เบี่ยงซ้ายใช้ทางเลี่ยงเมืองขอนแก่น ทล.230"
            )
        ),
        "south_phuket" to listOf(
            CheckpointAlert(
                id = "pack_cp_phuket_402",
                reporterId = "checkdan_pack",
                reporterName = "CheckDan ภาคใต้",
                title = "ด่านตรวจกวดขันวินัยจราจร ถนนเทพกระษัตรี",
                roadName = "ทางหลวง 402 แยกอนุสาวรีย์ท้าวเทพกระษัตรี",
                province = "ภูเก็ต",
                category = CheckpointCategory.TRAFFIC_LAW.name,
                severity = AlertSeverity.HIGH.name,
                source = AlertSource.CHECKDAN_COMMUNITY.name,
                lat = 7.9810,
                lng = 98.3520,
                confirmCount = 12L,
                description = "ชะลอตัวสะสมช่วงแยกอนุสาวรีย์ฯ แนะนำเผื่อเวลาเดินทาง",
                detourHint = "ใช้เส้นทางเลี่ยงกะทู้-ถนนเฉลิมพระเกียรติ ร.9"
            )
        ),
        "west_kanchanaburi" to listOf(
            CheckpointAlert(
                id = "pack_cp_kanchanaburi_323",
                reporterId = "checkdan_pack",
                reporterName = "CheckDan ภาคตะวันตก",
                title = "ด่านตรวจความมั่นคง ไทรโยค (ทล.323)",
                roadName = "ทางหลวง 323 ช่วง อ.ไทรโยค (พื้นที่อับสัญญาณ)",
                province = "กาญจนบุรี",
                category = CheckpointCategory.SECURITY.name,
                severity = AlertSeverity.MEDIUM.name,
                source = AlertSource.CHECKDAN_COMMUNITY.name,
                lat = 14.2340,
                lng = 99.1850,
                confirmCount = 6L,
                description = "จุดตรวจความมั่นคงและเอกสารประจำเส้นทางทองผาภูมิ-สังขละบุรี",
                detourHint = "เตรียมเอกสารให้พร้อม หรือใช้ ทล.3199 เลียบเขื่อนศรีนครินทร์"
            )
        )
    )

    val extendedRegionalPresets: List<RoutePreset> = listOf(
        RoutePreset(
            id = "preset_east_pattaya",
            titleTh = "ชลบุรี → พัทยา (เลี่ยงด่านสุขุมวิท ทล.3)",
            regionId = "east_pattaya",
            province = "ชลบุรี",
            primaryRoute = RouteOption(
                id = "route_primary_east3",
                labelTh = "ถนนสุขุมวิทสายเก่า (ทล.3)",
                summaryTh = "ผ่านจุดตรวจความเร็วศรีราชา • รถบรรทุกชะลอตัว",
                originName = "ตัวเมืองชลบุรี",
                destinationName = "พัทยาเหนือ",
                isDetourRecommended = false,
                distanceKm = 52.4,
                estimatedMinutes = 68,
                savedMinutesVsPrimary = 0,
                checkpointCountOnRoute = 1,
                trafficLevel = TrafficLevel.HEAVY,
                waypoints = listOf(
                    LatLngPoint(13.3560, 100.9820),
                    LatLngPoint(13.1710, 100.9310),
                    LatLngPoint(13.0810, 100.9160),
                    LatLngPoint(12.9360, 100.8960)
                ),
                steps = listOf(
                    TurnStep(800, "ตรงไปตามถนนสุขุมวิท ทล.3 มุ่งหน้าศรีราชา", "STRAIGHT", "ถนนสุขุมวิท (ทล.3)"),
                    TurnStep(1500, "ระวังจุดตรวจจับความเร็วและชะลอตัวช่วงอ่าวอุดม", "STRAIGHT", "ทล.3 ศรีราชา", true),
                    TurnStep(900, "ตรงเข้าสู่พัทยาเหนือ ถึงจุดหมาย", "ARRIVE", "ถนนพัทยาเหนือ")
                )
            ),
            detourRoute = RouteOption(
                id = "route_detour_motorway7",
                labelTh = "เส้นทางเลี่ยงแนะนำ (มอเตอร์เวย์สาย 7)",
                summaryTh = "ปลอดด่านตรวจชะลอตัว • ประหยัดเวลา 22 นาที",
                originName = "ตัวเมืองชลบุรี",
                destinationName = "พัทยาเหนือ",
                isDetourRecommended = true,
                distanceKm = 54.0,
                estimatedMinutes = 46,
                savedMinutesVsPrimary = 22,
                checkpointCountOnRoute = 0,
                trafficLevel = TrafficLevel.CLEAR,
                waypoints = listOf(
                    LatLngPoint(13.3410, 100.9920),
                    LatLngPoint(13.2180, 101.0050),
                    LatLngPoint(13.0950, 100.9980),
                    LatLngPoint(12.9420, 100.9410)
                ),
                steps = listOf(
                    TurnStep(600, "เบี่ยงซ้ายขึ้นทางหลวงพิเศษมอเตอร์เวย์สาย 7", "DETOUR", "มอเตอร์เวย์สาย 7"),
                    TurnStep(4200, "ตรงไปตามมอเตอร์เวย์สาย 7 เลี่ยงการจราจรหน้าแหลมฉบัง", "STRAIGHT", "มอเตอร์เวย์สาย 7"),
                    TurnStep(900, "ออกด่านพัทยา เข้าสู่ถนนพัทยาเหนือ ถึงจุดหมาย", "ARRIVE", "ถนนพัทยาเหนือ")
                )
            )
        ),
        RoutePreset(
            id = "preset_west_kanchanaburi",
            titleTh = "กาญจนบุรี → ทองผาภูมิ (จุดอับสัญญาณออฟไลน์)",
            regionId = "west_kanchanaburi",
            province = "กาญจนบุรี",
            primaryRoute = RouteOption(
                id = "route_primary_hwy323",
                labelTh = "ทางหลวง 323 ไทรโยค",
                summaryTh = "ผ่านด่านความมั่นคงไทรโยค • สัญญาณมือถืออ่อนมาก",
                originName = "ตัวเมืองกาญจนบุรี",
                destinationName = "ทองผาภูมิ",
                isDetourRecommended = false,
                distanceKm = 138.0,
                estimatedMinutes = 132,
                savedMinutesVsPrimary = 0,
                checkpointCountOnRoute = 1,
                trafficLevel = TrafficLevel.MODERATE,
                waypoints = listOf(
                    LatLngPoint(14.0228, 99.5328),
                    LatLngPoint(14.1220, 99.3810),
                    LatLngPoint(14.2340, 99.1850),
                    LatLngPoint(14.3420, 98.9820)
                ),
                steps = listOf(
                    TurnStep(1100, "มุ่งหน้าทิศตะวันตกเฉียงเหนือตามทางหลวง 323", "STRAIGHT", "ทางหลวง 323"),
                    TurnStep(3200, "ระวังด่านตรวจความมั่นคงไทรโยคและพื้นที่อับสัญญาณ", "STRAIGHT", "ทล.323 ไทรโยค", true),
                    TurnStep(1200, "เข้าสู่เขต อ.ทองผาภูมิ ถึงจุดหมาย", "ARRIVE", "ทองผาภูมิ")
                )
            ),
            detourRoute = RouteOption(
                id = "route_detour_hwy3199",
                labelTh = "เส้นทางเลี่ยงวิวเขื่อน (ทล.3199 ออฟไลน์เต็มระบบ)",
                summaryTh = "ถนนโล่ง ขับสบาย รองรับนำทางและเสียงไทยออฟไลน์ 100%",
                originName = "ตัวเมืองกาญจนบุรี",
                destinationName = "ทองผาภูมิ",
                isDetourRecommended = true,
                distanceKm = 142.5,
                estimatedMinutes = 124,
                savedMinutesVsPrimary = 8,
                checkpointCountOnRoute = 0,
                trafficLevel = TrafficLevel.CLEAR,
                waypoints = listOf(
                    LatLngPoint(14.0228, 99.5328),
                    LatLngPoint(14.1420, 99.4520),
                    LatLngPoint(14.2580, 99.3120),
                    LatLngPoint(14.3420, 98.9820)
                ),
                steps = listOf(
                    TurnStep(750, "เบี่ยงขวาเข้าทางหลวง 3199 มุ่งหน้าเขื่อนศรีนครินทร์", "DETOUR", "ทางหลวง 3199"),
                    TurnStep(4800, "ตรงไปตามแนวสันเขาออฟไลน์ สัญญาณนำทางไทยพร้อมต่อเนื่อง", "STRAIGHT", "ทล.3199"),
                    TurnStep(950, "เชื่อมเข้าสู่ตัวอำเภอทองผาภูมิ ถึงจุดหมายโดยสวัสดิภาพ", "ARRIVE", "ทองผาภูมิ")
                )
            )
        )
    )
}

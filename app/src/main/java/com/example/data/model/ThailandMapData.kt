package com.example.data.model

import com.example.data.local.OfflineMapRegionEntity
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object ThailandMapData {

    const val CHECKDAN_FACEBOOK_URL = "https://www.facebook.com/checkdan"

    val thaiProvinces = listOf(
        "กรุงเทพมหานคร",
        "นนทบุรี",
        "ปทุมธานี",
        "สมุทรปราการ",
        "ชลบุรี",
        "เชียงใหม่",
        "ขอนแก่น",
        "ภูเก็ต",
        "กาญจนบุรี",
        "นครราชสีมา"
    )

    val defaultOfflineRegions = listOf(
        OfflineMapRegionEntity(
            regionId = "bkk_metro",
            nameTh = "กรุงเทพฯ และปริมณฑล",
            provincesSummary = "กทม. • นนทบุรี • ปทุมธานี • สมุทรปราการ",
            sizeMb = 64,
            roadCorridorsCount = 148,
            deadZoneCoverage = "อุโมงค์ลอดแยก • ทางด่วนชั้นใน • ชานเมือง",
            centerLat = 13.7563,
            centerLng = 100.5450,
            downloaded = true,
            lastSyncedEpochMs = System.currentTimeMillis()
        ),
        OfflineMapRegionEntity(
            regionId = "north_cm",
            nameTh = "ภาคเหนือ (เชียงใหม่-แม่ฮ่องสอน)",
            provincesSummary = "เชียงใหม่ • ลำพูน • เชียงราย • แม่ฮ่องสอน",
            sizeMb = 82,
            roadCorridorsCount = 96,
            deadZoneCoverage = "ดอยสุเทพ • ทางหลวง 1095 ปาย • อินทนนท์ (จุดอับสัญญาณสูง)",
            centerLat = 18.7883,
            centerLng = 98.9853,
            downloaded = true,
            lastSyncedEpochMs = System.currentTimeMillis()
        ),
        OfflineMapRegionEntity(
            regionId = "east_pattaya",
            nameTh = "ภาคตะวันออก (ชลบุรี-พัทยา-ระยอง)",
            provincesSummary = "ชลบุรี • ระยอง • จันทบุรี • มอเตอร์เวย์สาย 7",
            sizeMb = 54,
            roadCorridorsCount = 84,
            deadZoneCoverage = "ถนนสุขุมวิทสายเก่า • เขาเขียว • อ่าวอุดม",
            centerLat = 13.1120,
            centerLng = 100.9280,
            downloaded = false,
            lastSyncedEpochMs = 0L
        ),
        OfflineMapRegionEntity(
            regionId = "isan_khonkaen",
            nameTh = "ภาคอีสาน (โคราช-ขอนแก่น-อุดรฯ)",
            provincesSummary = "นครราชสีมา • ขอนแก่น • อุดรธานี • ถนนมิตรภาพ",
            sizeMb = 76,
            roadCorridorsCount = 112,
            deadZoneCoverage = "เขาใหญ่-ปากช่อง • ลำตะคอง • ทางเลี่ยงเมืองขอนแก่น",
            centerLat = 16.4322,
            centerLng = 102.8236,
            downloaded = false,
            lastSyncedEpochMs = 0L
        ),
        OfflineMapRegionEntity(
            regionId = "south_phuket",
            nameTh = "ภาคใต้ (ภูเก็ต-พังงา-กระบี่)",
            provincesSummary = "ภูเก็ต • พังงา • กระบี่ • สุราษฎร์ธานี",
            sizeMb = 68,
            roadCorridorsCount = 91,
            deadZoneCoverage = "เขาป่าตอง • เขาสก • สะพานสารสิน",
            centerLat = 7.8804,
            centerLng = 98.3923,
            downloaded = false,
            lastSyncedEpochMs = 0L
        ),
        OfflineMapRegionEntity(
            regionId = "west_kanchanaburi",
            nameTh = "ภาคตะวันตก (กาญจนบุรี-สังขละบุรี)",
            provincesSummary = "กาญจนบุรี • ราชบุรี • เพชรบุรี • ทางหลวง 323",
            sizeMb = 58,
            roadCorridorsCount = 67,
            deadZoneCoverage = "ทองผาภูมิ • สังขละบุรี • เขื่อนศรีนครินทร์ (พื้นที่ห่างไกล)",
            centerLat = 14.0228,
            centerLng = 99.5328,
            downloaded = false,
            lastSyncedEpochMs = 0L
        )
    )

    // Bundled Thai arterial corridors for the High-Stability Offline Vector Map Engine
    val bangkokCorridors = listOf(
        RoadCorridor(
            nameTh = "ถนนพระราม 9",
            province = "กรุงเทพมหานคร",
            trafficLevel = TrafficLevel.HEAVY,
            points = listOf(
                LatLngPoint(13.7582, 100.5655),
                LatLngPoint(13.7550, 100.5760),
                LatLngPoint(13.7518, 100.5920),
                LatLngPoint(13.7480, 100.6150),
                LatLngPoint(13.7435, 100.6420)
            )
        ),
        RoadCorridor(
            nameTh = "ถนนเพชรบุรีตัดใหม่ (ทางเลี่ยง)",
            province = "กรุงเทพมหานคร",
            trafficLevel = TrafficLevel.CLEAR,
            points = listOf(
                LatLngPoint(13.7512, 100.5410),
                LatLngPoint(13.7478, 100.5640),
                LatLngPoint(13.7445, 100.5850),
                LatLngPoint(13.7418, 100.6060),
                LatLngPoint(13.7395, 100.6350)
            )
        ),
        RoadCorridor(
            nameTh = "ถนนสุขุมวิท",
            province = "กรุงเทพมหานคร",
            trafficLevel = TrafficLevel.MODERATE,
            points = listOf(
                LatLngPoint(13.7450, 100.5340),
                LatLngPoint(13.7375, 100.5605),
                LatLngPoint(13.7295, 100.5785),
                LatLngPoint(13.7195, 100.5940),
                LatLngPoint(13.7055, 100.6015)
            )
        ),
        RoadCorridor(
            nameTh = "ถนนรัชดาภิเษก",
            province = "กรุงเทพมหานคร",
            trafficLevel = TrafficLevel.MODERATE,
            points = listOf(
                LatLngPoint(13.8065, 100.5745),
                LatLngPoint(13.7885, 100.5740),
                LatLngPoint(13.7670, 100.5700),
                LatLngPoint(13.7550, 100.5660),
                LatLngPoint(13.7375, 100.5605)
            )
        ),
        RoadCorridor(
            nameTh = "ทางด่วนศรีรัช / วิภาวดีรังสิต",
            province = "กรุงเทพมหานคร",
            trafficLevel = TrafficLevel.CLEAR,
            points = listOf(
                LatLngPoint(13.8160, 100.5585),
                LatLngPoint(13.7920, 100.5565),
                LatLngPoint(13.7690, 100.5480),
                LatLngPoint(13.7570, 100.5380),
                LatLngPoint(13.7360, 100.5250)
            )
        ),
        RoadCorridor(
            nameTh = "ถนนลาดพร้าว - ประดิษฐ์มนูธรรม",
            province = "กรุงเทพมหานคร",
            trafficLevel = TrafficLevel.HEAVY,
            points = listOf(
                LatLngPoint(13.8130, 100.5610),
                LatLngPoint(13.8020, 100.5840),
                LatLngPoint(13.7880, 100.6060),
                LatLngPoint(13.7720, 100.6250),
                LatLngPoint(13.7580, 100.6380)
            )
        )
    )

    val routePresets = listOf(
        RoutePreset(
            id = "preset_victory_rama9",
            titleTh = "อนุสาวรีย์ชัยฯ → ศรีนครินทร์ (เลี่ยงด่านพระราม 9)",
            regionId = "bkk_metro",
            province = "กรุงเทพมหานคร",
            primaryRoute = RouteOption(
                id = "route_primary_rama9",
                labelTh = "เส้นทางหลัก (ถนนพระราม 9)",
                summaryTh = "ผ่านจุดตั้งด่าน 2 จุด • รถชะลอตัวสะสมแยก อสมท.",
                originName = "อนุสาวรีย์ชัยสมรภูมิ",
                destinationName = "แยกศรีนครินทร์-พัฒนาการ",
                isDetourRecommended = false,
                distanceKm = 13.8,
                estimatedMinutes = 36,
                savedMinutesVsPrimary = 0,
                checkpointCountOnRoute = 2,
                trafficLevel = TrafficLevel.HEAVY,
                waypoints = listOf(
                    LatLngPoint(13.7649, 100.5383),
                    LatLngPoint(13.7615, 100.5540),
                    LatLngPoint(13.7555, 100.5745),
                    LatLngPoint(13.7518, 100.5920),
                    LatLngPoint(13.7465, 100.6185),
                    LatLngPoint(13.7410, 100.6410)
                ),
                steps = listOf(
                    TurnStep(350, "มุ่งหน้าทิศตะวันออกเข้าสู่ถนนดินแดง", "STRAIGHT", "ถนนดินแดง"),
                    TurnStep(850, "ระวังด่านกวดขันวินัยจราจร หน้าแยก อสมท. ชิดเลนขวา", "STRAIGHT", "ถนนพระราม 9", true),
                    TurnStep(1400, "ผ่านแยกผังเมือง มุ่งหน้าทางต่างระดับรามคำแหง", "STRAIGHT", "ถนนพระราม 9", true),
                    TurnStep(600, "เบี่ยงซ้ายออกถนนศรีนครินทร์ ถึงจุดหมายด้านซ้าย", "ARRIVE", "ถนนศรีนครินทร์")
                )
            ),
            detourRoute = RouteOption(
                id = "route_detour_phetchaburi",
                labelTh = "เส้นทางเลี่ยงแนะนำ (เพชรบุรีตัดใหม่-พัฒนาการ)",
                summaryTh = "ปลอดด่านตรวจ 100% • ประหยัดเวลา 12 นาที",
                originName = "อนุสาวรีย์ชัยสมรภูมิ",
                destinationName = "แยกศรีนครินทร์-พัฒนาการ",
                isDetourRecommended = true,
                distanceKm = 14.4,
                estimatedMinutes = 24,
                savedMinutesVsPrimary = 12,
                checkpointCountOnRoute = 0,
                trafficLevel = TrafficLevel.CLEAR,
                waypoints = listOf(
                    LatLngPoint(13.7649, 100.5383),
                    LatLngPoint(13.7520, 100.5415),
                    LatLngPoint(13.7478, 100.5640),
                    LatLngPoint(13.7445, 100.5850),
                    LatLngPoint(13.7398, 100.6110),
                    LatLngPoint(13.7410, 100.6410)
                ),
                steps = listOf(
                    TurnStep(400, "เบี่ยงขวาเข้าถนนพญาไท แล้วเลี้ยวซ้ายเข้าถนนเพชรบุรี", "DETOUR", "ถนนเพชรบุรี"),
                    TurnStep(1900, "ตรงไปตามถนนเพชรบุรีตัดใหม่ เลี่ยงด่านแยกพระราม 9", "STRAIGHT", "ถนนเพชรบุรีตัดใหม่"),
                    TurnStep(1200, "ขึ้นสะพานข้ามแยกคลองตัน เข้าสู่ถนนพัฒนาการ", "RIGHT", "ถนนพัฒนาการ"),
                    TurnStep(500, "เลี้ยวซ้ายเข้าสู่แยกศรีนครินทร์-พัฒนาการ ถึงจุดหมาย", "ARRIVE", "ถนนศรีนครินทร์")
                )
            )
        ),
        RoutePreset(
            id = "preset_latphrao_asoke",
            titleTh = "ห้าแยกลาดพร้าว → อโศก-สุขุมวิท (เลี่ยงด่านรัชดา)",
            regionId = "bkk_metro",
            province = "กรุงเทพมหานคร",
            primaryRoute = RouteOption(
                id = "route_primary_ratchada",
                labelTh = "เส้นทางหลัก (ถนนรัชดาภิเษก)",
                summaryTh = "ผ่านด่านตรวจแอลกอฮอล์หน้าศาลอาญา • ติดสะสม",
                originName = "ห้าแยกลาดพร้าว",
                destinationName = "แยกอโศกมนตรี",
                isDetourRecommended = false,
                distanceKm = 10.6,
                estimatedMinutes = 34,
                savedMinutesVsPrimary = 0,
                checkpointCountOnRoute = 2,
                trafficLevel = TrafficLevel.HEAVY,
                waypoints = listOf(
                    LatLngPoint(13.8135, 100.5612),
                    LatLngPoint(13.8035, 100.5745),
                    LatLngPoint(13.7840, 100.5740),
                    LatLngPoint(13.7640, 100.5690),
                    LatLngPoint(13.7375, 100.5605)
                ),
                steps = listOf(
                    TurnStep(500, "เข้าถนนลาดพร้าว เลี้ยวขวาเข้ารัชดาภิเษก", "RIGHT", "ถนนรัชดาภิเษก"),
                    TurnStep(1100, "ระวังด่านตรวจใกล้แยกรัชโยธิน-สุทธิสาร", "STRAIGHT", "ถนนรัชดาภิเษก", true),
                    TurnStep(900, "ลงอุโมงค์ห้วยขวาง มุ่งหน้าแยกอโศก", "STRAIGHT", "ถนนอโศกมนตรี", true),
                    TurnStep(300, "ถึงแยกอโศกมนตรี", "ARRIVE", "ถนนสุขุมวิท")
                )
            ),
            detourRoute = RouteOption(
                id = "route_detour_vibhavadi",
                labelTh = "เส้นทางเลี่ยงแนะนำ (วิภาวดี-ทางด่วนดินแดง)",
                summaryTh = "เลี่ยงด่านรัชดาและรถติดอุโมงค์ • ประหยัดเวลา 14 นาที",
                originName = "ห้าแยกลาดพร้าว",
                destinationName = "แยกอโศกมนตรี",
                isDetourRecommended = true,
                distanceKm = 11.2,
                estimatedMinutes = 20,
                savedMinutesVsPrimary = 14,
                checkpointCountOnRoute = 0,
                trafficLevel = TrafficLevel.CLEAR,
                waypoints = listOf(
                    LatLngPoint(13.8135, 100.5612),
                    LatLngPoint(13.7920, 100.5565),
                    LatLngPoint(13.7690, 100.5480),
                    LatLngPoint(13.7510, 100.5505),
                    LatLngPoint(13.7375, 100.5605)
                ),
                steps = listOf(
                    TurnStep(450, "เบี่ยงขวาเข้าถนนวิภาวดีรังสิตฝั่งขาเข้า", "DETOUR", "ถนนวิภาวดีรังสิต"),
                    TurnStep(2100, "ใช้ช่องทางด่วนวิภาวดี มุ่งหน้าสามเหลี่ยมดินแดง", "STRAIGHT", "ถนนวิภาวดีรังสิต"),
                    TurnStep(1100, "เลี้ยวซ้ายเข้าถนนเพชรบุรี แล้วเลี้ยวขวาเข้าซอยอโศก", "LEFT", "ถนนอโศกมนตรี"),
                    TurnStep(400, "ถึงแยกอโศกมนตรีอย่างคล่องตัว", "ARRIVE", "แยกอโศกมนตรี")
                )
            )
        ),
        RoutePreset(
            id = "preset_chiangmai_offline",
            titleTh = "เชียงใหม่ (คูเมือง) → ม่อนแจ่ม (เส้นทางภูเขาออฟไลน์)",
            regionId = "north_cm",
            province = "เชียงใหม่",
            primaryRoute = RouteOption(
                id = "route_primary_maerim",
                labelTh = "ทางหลวง 107 แม่ริม (สายหลัก)",
                summaryTh = "มีด่านตรวจความมั่นคงแม่ริม • โค้งชันบางช่วง",
                originName = "ประตูท่าแพ เชียงใหม่",
                destinationName = "ม่อนแจ่ม อ.แม่ริม",
                isDetourRecommended = false,
                distanceKm = 36.2,
                estimatedMinutes = 58,
                savedMinutesVsPrimary = 0,
                checkpointCountOnRoute = 1,
                trafficLevel = TrafficLevel.MODERATE,
                waypoints = listOf(
                    LatLngPoint(18.7877, 98.9931),
                    LatLngPoint(18.8420, 98.9720),
                    LatLngPoint(18.9120, 98.9430),
                    LatLngPoint(18.9360, 98.8230)
                ),
                steps = listOf(
                    TurnStep(1200, "ออกจากคูเมืองมุ่งหน้าทิศเหนือ ทางหลวง 107", "STRAIGHT", "ถนนโชตนา (ทล.107)"),
                    TurnStep(2400, "ระวังด่านตรวจความมั่นคงและตรวจความเร็วช่วง อ.แม่ริม", "STRAIGHT", "ทล.107 แม่ริม", true),
                    TurnStep(3200, "เลี้ยวซ้ายเข้า ทล.1096 เส้นทางขึ้นเขา (ระบบออฟไลน์พร้อม)", "LEFT", "ทล.1096 แม่ริม-สะเมิง"),
                    TurnStep(800, "ถึงม่อนแจ่มโดยสวัสดิภาพ", "ARRIVE", "ม่อนแจ่ม")
                )
            ),
            detourRoute = RouteOption(
                id = "route_detour_canal_road",
                labelTh = "เส้นทางเลี่ยงแนะนำ (คันคลองชลประทาน-ห้วยตึงเฒ่า)",
                summaryTh = "ถนนโล่ง วิวภูเขา รองรับนำทางออฟไลน์จุดอับสัญญาณ 100%",
                originName = "ประตูท่าแพ เชียงใหม่",
                destinationName = "ม่อนแจ่ม อ.แม่ริม",
                isDetourRecommended = true,
                distanceKm = 37.5,
                estimatedMinutes = 47,
                savedMinutesVsPrimary = 11,
                checkpointCountOnRoute = 0,
                trafficLevel = TrafficLevel.CLEAR,
                waypoints = listOf(
                    LatLngPoint(18.7877, 98.9931),
                    LatLngPoint(18.8020, 98.9580),
                    LatLngPoint(18.8750, 98.9480),
                    LatLngPoint(18.9210, 98.8850),
                    LatLngPoint(18.9360, 98.8230)
                ),
                steps = listOf(
                    TurnStep(700, "เลี้ยวขวาเข้าถนนห้วยแก้ว แล้วใช้ถนนคันคลองชลประทาน (ทล.121)", "DETOUR", "ถนนคันคลองชลประทาน"),
                    TurnStep(3600, "ตรงไปผ่านห้วยตึงเฒ่า เลี่ยงการจราจรหนาแน่นตัวเมืองแม่ริม", "STRAIGHT", "ทล.121"),
                    TurnStep(2800, "เชื่อมเข้าสู่เส้นทางขึ้นเขา ทล.1096 (แผนที่ออฟไลน์ทำงานเต็มระบบ)", "LEFT", "ทล.1096"),
                    TurnStep(600, "ถึงม่อนแจ่ม เส้นทางปลอดโปร่ง", "ARRIVE", "ม่อนแจ่ม")
                )
            )
        )
    )

    // Local offline fallback checkpoint snapshots so offline dead-zone maps & alerts are immediately functional
    // Live Firestore crowdsourced alerts are merged on top of these offline snapshots!
    val bundledOfflineCheckpoints = listOf(
        CheckpointAlert(
            id = "offline_cp_rama9",
            reporterId = "checkdan_seed",
            reporterName = "CheckDan ชุมชน",
            title = "ด่านตรวจแอลกอฮอล์ ถนนพระราม 9 ขาออก",
            roadName = "ถนนพระราม 9 ขาออก หน้าปากทาง RCA",
            province = "กรุงเทพมหานคร",
            category = CheckpointCategory.ALCOHOL.name,
            severity = AlertSeverity.HIGH.name,
            source = AlertSource.CHECKDAN_COMMUNITY.name,
            status = "active",
            visibility = "public",
            lat = 13.7552,
            lng = 100.5762,
            confirmCount = 14L,
            clearVotes = 0L,
            description = "ตั้งกรวย 2 เลนซ้าย เจ้าหน้าที่ตรวจเอกสารและแอลกอฮอล์ ท้ายแถวสะสมแยก อสมท.",
            detourHint = "เบี่ยงซ้ายเข้าถนนเพชรบุรีตัดใหม่ หรือขึ้นทางด่วนศรีรัช"
        ),
        CheckpointAlert(
            id = "offline_cp_ratchada",
            reporterId = "checkdan_seed",
            reporterName = "CheckDan ชุมชน",
            title = "ด่านกวดขันวินัยจราจร รัชดาฯ-สุทธิสาร",
            roadName = "ถนนรัชดาภิเษก ขาเข้า ก่อนลงอุโมงค์สุทธิสาร",
            province = "กรุงเทพมหานคร",
            category = CheckpointCategory.TRAFFIC_LAW.name,
            severity = AlertSeverity.MEDIUM.name,
            source = AlertSource.CHECKDAN_COMMUNITY.name,
            status = "active",
            visibility = "public",
            lat = 13.7885,
            lng = 100.5740,
            confirmCount = 9L,
            clearVotes = 1L,
            description = "กวดขันหมวกกันน็อก ใบขับขี่ และช่องทางเดินรถ ชะลอตัว 400 เมตร",
            detourHint = "ใช้ถนนวิภาวดีรังสิต หรือซอยอินทามระเพื่อเลี่ยงจุดตั้งด่าน"
        ),
        CheckpointAlert(
            id = "offline_cp_asoke",
            reporterId = "checkdan_seed",
            reporterName = "ผู้ใช้เดินทาง กทม.",
            title = "รถติดหนักสะสม แยกอโศก-สุขุมวิท",
            roadName = "ถนนอโศกมนตรี ขาเข้า แยกเทอร์มินอล 21",
            province = "กรุงเทพมหานคร",
            category = CheckpointCategory.CONGESTION.name,
            severity = AlertSeverity.MEDIUM.name,
            source = AlertSource.CROWDSOURCED.name,
            status = "active",
            visibility = "public",
            lat = 13.7395,
            lng = 100.5612,
            confirmCount = 11L,
            clearVotes = 0L,
            description = "การจราจรติดขัดสะสมยาวถึงแยกเพชรบุรี แนะนำเผื่อเวลา 15 นาที",
            detourHint = "ใช้ทางลัดซอยสุขุมวิท 23 หรือซอยนานาเชื่อมออกพระราม 4"
        ),
        CheckpointAlert(
            id = "offline_cp_maerim",
            reporterId = "checkdan_seed",
            reporterName = "CheckDan ภาคเหนือ",
            title = "ด่านตรวจความมั่นคง แม่ริม (ทล.107)",
            roadName = "ทางหลวง 107 เชียงใหม่-ฝาง หน้าศูนย์ราชการแม่ริม",
            province = "เชียงใหม่",
            category = CheckpointCategory.SECURITY.name,
            severity = AlertSeverity.MEDIUM.name,
            source = AlertSource.CHECKDAN_COMMUNITY.name,
            status = "active",
            visibility = "public",
            lat = 18.9120,
            lng = 98.9430,
            confirmCount = 7L,
            clearVotes = 0L,
            description = "ตั้งด่านตรวจความมั่นคงและตรวจความเร็วขาขึ้นม่อนแจ่ม",
            detourHint = "ใช้ถนนคันคลองชลประทาน ทล.121 ผ่านห้วยตึงเฒ่า"
        )
    )

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
        val earthRadiusM = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadiusM * c).toInt()
    }
}

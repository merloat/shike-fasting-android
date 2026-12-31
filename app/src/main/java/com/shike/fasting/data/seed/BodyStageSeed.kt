package com.shike.fasting.data.seed

import com.shike.fasting.data.local.entity.AchievementEntity
import com.shike.fasting.data.local.entity.FastingPlanEntity
import com.shike.fasting.data.local.entity.ReminderSettingEntity
import com.shike.fasting.designSystem.components.BodyStageArtworkType
import com.shike.fasting.domain.model.BodyStageTopic
import com.shike.fasting.domain.model.FastingPlanType
import com.shike.fasting.domain.model.PlanCatalogItem
import com.shike.fasting.domain.model.ReminderType

/**
 * Scientifically careful physiological education topics and fasting plan catalog.
 * Carefully avoids presenting elapsed time as a biological test result or asserting
 * unmeasured internal states (no "you are burning fat now", "ketosis active", "autophagy started").
 */
object BodyStageSeed {

    val topics: List<BodyStageTopic> = listOf(
        BodyStageTopic(
            id = "stage_digestion",
            order = 1,
            artwork = BodyStageArtworkType.DIGESTION,
            title = "餐后消化与营养吸收",
            typicalWindowLabel = "餐后数小时内（参考科普）",
            minReferenceHour = 0f,
            maxReferenceHour = 3f,
            oneLineSummary = "进食后胃肠道逐步分解食物，碳水化合物、蛋白质和脂肪开始被吸收进入循环系统。",
            scientificExplanation = "一餐之后，消化道通过机械蠕动与消化酶分解食物。营养吸收的节奏因餐食体积、膳食纤维、蛋白质和脂肪比例不同而有明显差异，并不是固定不变的时间表。",
            possibleSensations = listOf("饱腹感较明显", "身体处于温和消化状态", "餐后不久可能略感放松或困倦"),
            dailyPrecautions = listOf("餐后避免立即剧烈运动", "留意进食速度与饱腹信号", "无需在餐后短时间内急于称重"),
            sourceCitation = "NIH MedlinePlus · Digestion; Anton et al., Obesity 2018 (PMC5783752)"
        ),
        BodyStageTopic(
            id = "stage_glucose_insulin",
            order = 2,
            artwork = BodyStageArtworkType.GLUCOSE_INSULIN,
            title = "血糖与胰岛素调节",
            typicalWindowLabel = "吸收后期（参考科普）",
            minReferenceHour = 3f,
            maxReferenceHour = 6f,
            oneLineSummary = "随着食物吸收趋于平缓，血糖与胰岛素水平通常会从餐后峰值逐步回落至餐间基线范围。",
            scientificExplanation = "在健康成年人中，进食引起的血糖升高会促使胰岛β细胞分泌胰岛素，帮助细胞摄取葡萄糖并促进肝糖原合成。随着消化吸收逐渐完成，胰岛素分泌趋于回落。具体幅度因食物升糖特性和个人代谢特征而异。",
            possibleSensations = listOf("饱腹感渐渐退去", "部分人会感到思维较清醒", "若上一餐精制碳水偏多，可能较早产生食欲"),
            dailyPrecautions = listOf("正常补充白水或无糖茶", "注意观察自己在不同餐食组合后的饥饿节奏"),
            sourceCitation = "Johns Hopkins Medicine · Intermittent Fasting; NIH NIDDK"
        ),
        BodyStageTopic(
            id = "stage_intermeal",
            order = 3,
            artwork = BodyStageArtworkType.INTERMEAL_ENERGY,
            title = "两餐之间的能量供应",
            typicalWindowLabel = "餐间空腹阶段（参考科普）",
            minReferenceHour = 6f,
            maxReferenceHour = 10f,
            oneLineSummary = "肠道营养输入减少后，身体依托既有储备维持大脑与日常活动所需的平稳能量供应。",
            scientificExplanation = "在两餐间隔及夜间睡眠期间，人体通过神经与激素协同机制保持血糖相对稳定。对于多数规律作息的人来说，这一阶段往往与夜间睡眠自然重叠，因此较容易平稳度过。",
            possibleSensations = listOf("可能出现短暂的食欲波动，随后逐渐缓和", "夜间通常在睡眠中度过"),
            dailyPrecautions = listOf("保持充足睡眠，睡眠不足更容易放大次日饥饿感", "感到口渴时及时少量饮水"),
            sourceCitation = "Anton et al., Flipping the Metabolic Switch, Obesity 2018 (PMC5783752)"
        ),
        BodyStageTopic(
            id = "stage_glycogen",
            order = 4,
            artwork = BodyStageArtworkType.HEPATIC_GLYCOGEN,
            title = "肝糖原参与能量调节",
            typicalWindowLabel = "较长餐间空腹（参考科普）",
            minReferenceHour = 10f,
            maxReferenceHour = 12f,
            oneLineSummary = "肝脏中储存的糖原会持续分解并释放葡萄糖，帮助维持平稳的血糖水平。",
            scientificExplanation = "肝脏是人体重要的短期能量缓冲库。空腹时间延长时，肝糖原分解对血糖维持的贡献增加；同时肝脏储备量受前一餐碳水摄入量、近期体力活动和体型等多重因素影响，个体差异非常大，无法仅凭时间判断储备是否耗尽。",
            possibleSensations = listOf("清晨醒来时可能感到胃部轻盈或轻度饥饿", "部分人会觉得专注度较稳定"),
            dailyPrecautions = listOf("起床后先喝一杯温水", "若感到明显头晕、手抖或乏力，请立即进食并停止本次计划"),
            sourceCitation = "de Cabo & Mattson, NEJM 2019; PMC5783752"
        ),
        BodyStageTopic(
            id = "stage_lipid",
            order = 5,
            artwork = BodyStageArtworkType.LIPID_CONTRIBUTION,
            title = "脂肪供能比例可能逐渐增加",
            typicalWindowLabel = "延长空腹窗口（参考科普）",
            minReferenceHour = 12f,
            maxReferenceHour = 16f,
            oneLineSummary = "随着空腹时间延长，身体可能逐渐增加脂肪酸在能量代谢中的供能比例。",
            scientificExplanation = "人体代谢文献指出，在连续空腹超过约 12 小时后，部分人体的游离脂肪酸动员和脂肪氧化比例可能呈现逐步上升趋势（被称为代谢底物转换的渐进过程）。这一变化是连续平滑的，而非在某一整点突然开启，且不能仅通过计时时长推断具体脂肪消耗量。",
            possibleSensations = listOf("不同人体验差异较大：有人觉得轻松，也有人会感到明显饥饿或畏寒"),
            dailyPrecautions = listOf("开餐第一餐优先选择均衡的蛋白质、蔬菜与复合碳水，避免暴饮暴食", "不建议为了追求更长时间而强忍不适"),
            sourceCitation = "Anton et al., Obesity 2018 (PMC5783752); TIMET Trial, Ann Intern Med 2024 (PMID 39348690)"
        ),
        BodyStageTopic(
            id = "stage_adaptation",
            order = 6,
            artwork = BodyStageArtworkType.METABOLIC_ADAPTATION,
            title = "较长空腹时间下的代谢适应",
            typicalWindowLabel = "更长时间空腹科普（参考）",
            minReferenceHour = 16f,
            maxReferenceHour = 24f,
            oneLineSummary = "在更长时间不进食时，人体会综合调动多种代谢通路维持内环境稳定，但个体耐受与风险也随之分化。",
            scientificExplanation = "关于更长时间空腹的细胞应激通路（例如自噬相关信号）的许多机制发现主要来自动物实验或体外研究，在人体中的触发条件、时间窗口与临床意义仍缺乏统一的直接测量标准。日常健康管理更应重视可持续性、营养充足与身体舒适度，而非盲目拉长空腹时长。",
            possibleSensations = listOf("可能出现注意力下降、口干、情绪烦躁或体位性头晕"),
            dailyPrecautions = listOf("日常轻断食通常无需盲目延长超过 16 小时", "一旦出现任何明显不适，请立即结束断食并补充营养与水分"),
            sourceCitation = "NHS Health Advice; Mayo Clinic; Time-Restricted Eating Review (PMC12829361)"
        )
    )

    fun topicForElapsedHours(elapsedHours: Float): BodyStageTopic {
        return topics.lastOrNull { elapsedHours >= it.minReferenceHour } ?: topics.first()
    }
}

object PlanCatalogSeed {
    val items: List<PlanCatalogItem> = listOf(
        PlanCatalogItem(
            type = FastingPlanType.PLAN_12_12,
            title = "12:12 温和节律",
            fastingHoursLabel = "断食 12 小时",
            eatingHoursLabel = "进食 12 小时",
            defaultStartMinuteOfDay = 20 * 60,
            fastingMinutes = 12 * 60,
            sampleSchedule = "08:00 — 20:00 进食 · 20:00 — 次日 08:00 断食",
            convenienceNote = "生活便利性高：作息改动小，保留规律三餐，大部分断食时段与夜间睡眠重合。",
            potentialBenefits = listOf(
                "生活便利性：较容易减少睡前零食与夜间随意进食。",
                "生活便利性：适合初次了解限时进食的人群观察自身饥饿规律。",
                "研究参考：规律的昼夜进食边界有助于减少晚间高热量加餐。"
            ),
            commonChallenges = listOf("若习惯吃夜宵，前几天晚间可能需要调整睡前放松习惯。"),
            precautions = listOf("注意保持三餐营养完整，无需在 12 小时进食窗口内刻意节食。"),
            scientificBasis = "Johns Hopkins Medicine & NIH 科普指出，减少夜间进食、与昼夜节律对齐是限时进食最温和的起步方式。"
        ),
        PlanCatalogItem(
            type = FastingPlanType.PLAN_14_10,
            title = "14:10 平衡节律",
            fastingHoursLabel = "断食 14 小时",
            eatingHoursLabel = "进食 10 小时",
            defaultStartMinuteOfDay = 19 * 60,
            fastingMinutes = 14 * 60,
            sampleSchedule = "09:00 — 19:00 进食 · 19:00 — 次日 09:00 断食",
            convenienceNote = "兼顾工作与家庭用餐：进食窗口相对灵活，适合多数上班族作为中长期节奏。",
            potentialBenefits = listOf(
                "生活便利性：较容易与通勤、工作午餐及家庭晚餐协调。",
                "研究参考：在部分成年人限时进食随机对照研究中（如 8–10 小时进食窗口试验），观察到温和的体重管理与部分代谢指标改善，但个体差异明显。"
            ),
            commonChallenges = listOf("早起上班族可能需要稍微推迟早餐，或相应提前晚餐结束时间。"),
            precautions = listOf("确保每日蛋白质、蔬果与全谷物摄入，避免因窗口缩短导致营养不足。"),
            scientificBasis = "TIMET 随机对照试验（Ann Intern Med 2024, PMID 39348690）及限时进食系统综述（PMC12829361）显示，8–10 小时进食窗口在部分超重或代谢综合征成年人中具有可行性与温和代谢获益，但并非人人适用。"
        ),
        PlanCatalogItem(
            type = FastingPlanType.PLAN_16_8,
            title = "16:8 经典限时",
            fastingHoursLabel = "断食 16 小时",
            eatingHoursLabel = "进食 8 小时",
            defaultStartMinuteOfDay = 18 * 60,
            fastingMinutes = 16 * 60,
            sampleSchedule = "10:00 — 18:00 进食 · 18:00 — 次日 10:00 断食",
            convenienceNote = "进食时段更加集中，需提前规划午餐与晚餐，适合已适应 12:12 或 14:10 且无不适感的成年人。",
            potentialBenefits = listOf(
                "生活便利性：进食边界明确，有助于减少零散零食摄入。",
                "研究参考：部分针对成年人的临床研究观察到一定的能量摄入自发下降及部分代谢指标改善，但不同研究结论并不完全一致，整体效果仍与饮食质量和总热量密切相关。"
            ),
            commonChallenges = listOf(
                "上午容易感到饥饿，对高强度体力活动或早间需要高度专注的工作可能带来困扰。",
                "社交晚餐较难完全配合固定 18:00 结束。"
            ),
            precautions = listOf(
                "更需要重视 8 小时窗口内的膳食均衡与足量蛋白质摄入。",
                "不要在开餐后报复性暴饮暴食；若经常头晕、乏力或情绪烦躁，应及时切回更温和方案。"
            ),
            scientificBasis = "Mayo Clinic 与限时进食系统综述（PMC12829361）指出，16:8 在部分成年人中可行，但减重与代谢改善幅度因人而异，且长期依从性与饮食质量同样关键。"
        )
    )
}

object DefaultSeedFactory {
    fun defaultPlans(): List<FastingPlanEntity> = listOf(
        FastingPlanEntity(
            id = "plan_12_12",
            code = FastingPlanType.PLAN_12_12.code,
            title = "12:12 温和节律",
            fastingMinutes = 12 * 60,
            eatingMinutes = 12 * 60,
            defaultStartMinuteOfDay = 20 * 60,
            weekendStartMinuteOfDay = 20 * 60 + 30,
            weekendFastingMinutes = 12 * 60,
            isSelected = false
        ),
        FastingPlanEntity(
            id = "plan_14_10",
            code = FastingPlanType.PLAN_14_10.code,
            title = "14:10 平衡节律",
            fastingMinutes = 14 * 60,
            eatingMinutes = 10 * 60,
            defaultStartMinuteOfDay = 19 * 60,
            weekendStartMinuteOfDay = 20 * 60,
            weekendFastingMinutes = 14 * 60,
            isSelected = true
        ),
        FastingPlanEntity(
            id = "plan_16_8",
            code = FastingPlanType.PLAN_16_8.code,
            title = "16:8 经典限时",
            fastingMinutes = 16 * 60,
            eatingMinutes = 8 * 60,
            defaultStartMinuteOfDay = 18 * 60,
            weekendStartMinuteOfDay = 19 * 60,
            weekendFastingMinutes = 16 * 60,
            isSelected = false
        ),
        FastingPlanEntity(
            id = "plan_custom",
            code = FastingPlanType.CUSTOM.code,
            title = "自定义方案",
            fastingMinutes = 13 * 60,
            eatingMinutes = 11 * 60,
            defaultStartMinuteOfDay = 19 * 60 + 30,
            weekendStartMinuteOfDay = 20 * 60,
            weekendFastingMinutes = 13 * 60,
            isSelected = false
        )
    )

    fun defaultReminders(): List<ReminderSettingEntity> = listOf(
        ReminderSettingEntity(id = ReminderType.FAST_UPCOMING.name, reminderType = ReminderType.FAST_UPCOMING.name, enabled = false, hour = 19, minute = 0, leadTimeMinutes = 15),
        ReminderSettingEntity(id = ReminderType.FAST_START.name, reminderType = ReminderType.FAST_START.name, enabled = false, hour = 19, minute = 0, leadTimeMinutes = 0),
        ReminderSettingEntity(id = ReminderType.FAST_GOAL_REACHED.name, reminderType = ReminderType.FAST_GOAL_REACHED.name, enabled = false, hour = 9, minute = 0, leadTimeMinutes = 0),
        ReminderSettingEntity(id = ReminderType.EATING_WINDOW_ENDING.name, reminderType = ReminderType.EATING_WINDOW_ENDING.name, enabled = false, hour = 19, minute = 0, leadTimeMinutes = 30),
        ReminderSettingEntity(id = ReminderType.WATER_REMINDER.name, reminderType = ReminderType.WATER_REMINDER.name, enabled = false, hour = 10, minute = 0, intervalMinutes = 120),
        ReminderSettingEntity(id = ReminderType.WEIGHT_REMINDER.name, reminderType = ReminderType.WEIGHT_REMINDER.name, enabled = false, hour = 7, minute = 45),
        ReminderSettingEntity(id = ReminderType.DAILY_CHECKIN.name, reminderType = ReminderType.DAILY_CHECKIN.name, enabled = false, hour = 21, minute = 0),
        ReminderSettingEntity(id = ReminderType.WEEKLY_REPORT.name, reminderType = ReminderType.WEEKLY_REPORT.name, enabled = false, hour = 20, minute = 0, repeatPattern = "WEEKENDS")
    )

    /**
     * Gentle, habit-oriented achievements — never rewards prolonged starvation or rapid weight loss.
     */
    fun defaultAchievements(): List<AchievementEntity> = listOf(
        AchievementEntity(
            id = "ach_first_record",
            code = "FIRST_RECORD",
            title = "第一次完成记录",
            description = "完成并保存你的第一条断食记录，开启温和节奏之旅。",
            iconKey = "sprout",
            targetCount = 1
        ),
        AchievementEntity(
            id = "ach_days_7",
            code = "DAYS_7",
            title = "累计记录 7 天",
            description = "累计有 7 天留下健康记录（断食、饮水、体重或打卡均可）。",
            iconKey = "calendar_7",
            targetCount = 7
        ),
        AchievementEntity(
            id = "ach_days_30",
            code = "DAYS_30",
            title = "累计记录 30 天",
            description = "累计 30 天持续关注自己的饮食与生活节律。",
            iconKey = "calendar_30",
            targetCount = 30
        ),
        AchievementEntity(
            id = "ach_weekly_summary",
            code = "WEEKLY_SUMMARY",
            title = "完成第一次周总结",
            description = "在趋势页查看一次基于真实数据生成的每周健康总结。",
            iconKey = "summary",
            targetCount = 1
        ),
        AchievementEntity(
            id = "ach_hydration_habit",
            code = "HYDRATION_5",
            title = "坚持记录饮水",
            description = "累计 5 天记录日常饮水，养成温和补水意识。",
            iconKey = "water",
            targetCount = 5
        ),
        AchievementEntity(
            id = "ach_rhythm_sleep",
            code = "REGULAR_RHYTHM",
            title = "建立规律作息",
            description = "累计完成 5 次身体感受或睡眠时长记录，了解自己的节奏。",
            iconKey = "rhythm",
            targetCount = 5
        )
    )

    fun defaultArticles() = KnowledgeContentSeed.articles
}

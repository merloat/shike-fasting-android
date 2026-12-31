package com.shike.fasting.domain.engine

import com.shike.fasting.domain.model.DiscomfortSymptom
import com.shike.fasting.domain.model.MoodLevel
import com.shike.fasting.domain.model.SafetyAlertLevel
import com.shike.fasting.domain.model.SafetyGuidance

/**
 * Evaluates user-reported symptoms and onboarding risk indicators to surface clear,
 * calm, non-alarmist health safety guidance.
 */
object SafetyAdvisor {

    fun evaluateSymptoms(
        symptoms: Set<DiscomfortSymptom>,
        mood: MoodLevel? = null
    ): SafetyGuidance {
        if (symptoms.any { it.isSevereEmergency }) {
            return SafetyGuidance(
                level = SafetyAlertLevel.EMERGENCY_HELP,
                title = "请立即停止断食并寻求紧急医疗帮助",
                message = "你选择了意识模糊或晕厥倾向等严重不适信号。请立刻坐下或平躺，补充少量水分或易消化食物（在清醒且可安全吞咽的前提下），并联系身边人员或立即拨打当地急救电话。",
                actions = listOf(
                    "立刻结束本次断食，不要勉强坚持",
                    "请身边亲友协助并尽快就医或拨打急救电话",
                    "在医生评估前不要再次尝试断食计划"
                )
            )
        }

        val concerning = symptoms.intersect(
            setOf(
                DiscomfortSymptom.DIZZINESS,
                DiscomfortSymptom.TREMORS,
                DiscomfortSymptom.COLD_SWEAT,
                DiscomfortSymptom.NAUSEA
            )
        )
        if (concerning.isNotEmpty() || mood == MoodLevel.UNCOMFORTABLE) {
            return SafetyGuidance(
                level = SafetyAlertLevel.STOP_FAST_RECOMMENDED,
                title = "身体发出不适信号，建议现在停止断食",
                message = "头晕、手抖、出冷汗、恶心或明显不适可能提示低血糖、脱水或当前计划不适合你的身体状态。随时结束断食完全正常，你的舒适与安全永远排在第一位。",
                actions = listOf(
                    "点击下方按钮立即结束本次断食，不需要任何补救或延长",
                    "先坐下休息，小口补充温水并适量进食清淡均衡的食物",
                    "若症状未缓解或反复出现，请及时咨询医疗专业人员"
                )
            )
        }

        if (DiscomfortSymptom.MILD_HUNGER in symptoms) {
            return SafetyGuidance(
                level = SafetyAlertLevel.GENTLE_CAUTION,
                title = "感受到轻微饥饿很常见",
                message = "可以先喝一杯温水、起身活动片刻并留意身体变化。如果饥饿感持续加重或影响工作学习，随时可以选择提前进食，或换用更温和的 12:12 节律。",
                actions = listOf(
                    "适量饮用白水或无糖淡茶",
                    "不舒服时随时结束断食，无需勉强"
                )
            )
        }

        return SafetyGuidance(
            level = SafetyAlertLevel.NONE,
            title = "",
            message = "",
            actions = emptyList()
        )
    }

    val discomfortGuideSections: List<Pair<String, String>> = listOf(
        "出现轻微饥饿或注意力短暂下降" to
            "可以先小口喝些温水、短暂休息或走动几分钟。若饥饿明显影响日常活动，直接进食即可，不必硬扛，后续也可以把计划调整为更轻松的 12:12 或缩短断食窗口。",
        "出现头晕、手抖、出冷汗、心慌或明显乏力" to
            "请立即停止断食并坐下休息，适当补充水分和碳水/均衡食物。这些表现可能与血糖偏低、体液不足或基础健康状况有关；若症状持续或反复出现，请尽快咨询医生。",
        "出现意识模糊、视物黑蒙或晕厥倾向" to
            "这是需要优先处理的严重信号：请立刻停止一切活动并平躺，呼唤身边人协助，及时联系医疗急救服务。",
        "哪些人群不建议自行尝试轻断食？" to
            "未成年人、孕期或哺乳期女性、有进食障碍史的人群不建议进行轻断食；体重过低、糖尿病患者、正在使用降糖药或需随餐服药的人群，以及存在慢性疾病者，务必先咨询医疗专业人员。你也可以随时在设置中切换到「仅记录健康数据」模式。"
    )
}

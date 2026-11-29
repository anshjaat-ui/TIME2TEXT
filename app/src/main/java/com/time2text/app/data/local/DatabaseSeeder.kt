package com.time2text.app.data.local

import com.time2text.app.domain.model.TemplateCategory

object DatabaseSeeder {

    fun defaultBuiltInTemplates(nowMillis: Long = System.currentTimeMillis()): List<MessageTemplateEntity> {
        return listOf(
            MessageTemplateEntity(
                title = "Midnight Birthday Wish",
                category = TemplateCategory.BIRTHDAY,
                messageBody = "Happy Birthday! Wishing you an amazing year ahead. Stay happy and keep shining!",
                isBuiltIn = true,
                createdAt = nowMillis
            ),
            MessageTemplateEntity(
                title = "Warm Birthday Note",
                category = TemplateCategory.BIRTHDAY,
                messageBody = "Happy Birthday! Hope your day is filled with laughter, good food, and wonderful memories.",
                isBuiltIn = true,
                createdAt = nowMillis
            ),
            MessageTemplateEntity(
                title = "Happy Anniversary",
                category = TemplateCategory.ANNIVERSARY,
                messageBody = "Happy Anniversary! Wishing you both many more years of joy, laughter, and adventure together.",
                isBuiltIn = true,
                createdAt = nowMillis
            ),
            MessageTemplateEntity(
                title = "Fresh Good Morning",
                category = TemplateCategory.GOOD_MORNING,
                messageBody = "Good morning! Hope today brings you great energy, calm focus, and something to smile about.",
                isBuiltIn = true,
                createdAt = nowMillis
            ),
            MessageTemplateEntity(
                title = "Peaceful Good Night",
                category = TemplateCategory.GOOD_NIGHT,
                messageBody = "Good night! Wishing you a restful sleep and a bright start tomorrow.",
                isBuiltIn = true,
                createdAt = nowMillis
            ),
            MessageTemplateEntity(
                title = "Big Congratulations",
                category = TemplateCategory.CONGRATULATIONS,
                messageBody = "Huge congratulations on your achievement! All your hard work truly paid off—so proud of you!",
                isBuiltIn = true,
                createdAt = nowMillis
            ),
            MessageTemplateEntity(
                title = "Heartfelt Thank You",
                category = TemplateCategory.THANK_YOU,
                messageBody = "Thank you so much for your help and kindness—it genuinely meant a lot to me.",
                isBuiltIn = true,
                createdAt = nowMillis
            ),
            MessageTemplateEntity(
                title = "Festival Greetings",
                category = TemplateCategory.FESTIVAL,
                messageBody = "Wishing you and your family warmth, happiness, peace, and prosperity this festive season!",
                isBuiltIn = true,
                createdAt = nowMillis
            ),
            MessageTemplateEntity(
                title = "Exam Best Wishes",
                category = TemplateCategory.EXAM_WISHES,
                messageBody = "All the very best for your exam today! Stay calm, trust your preparation, and give it your best.",
                isBuiltIn = true,
                createdAt = nowMillis
            ),
            MessageTemplateEntity(
                title = "Important Follow-Up Reminder",
                category = TemplateCategory.IMPORTANT_REMINDERS,
                messageBody = "Friendly reminder about our scheduled check-in today. Let me know once you're ready!",
                isBuiltIn = true,
                createdAt = nowMillis
            ),
            MessageTemplateEntity(
                title = "Personal Quick Note",
                category = TemplateCategory.CUSTOM,
                messageBody = "Hey! Just wanted to check in and see how everything is going on your end.",
                isBuiltIn = true,
                createdAt = nowMillis
            )
        )
    }
}

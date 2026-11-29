package com.time2text.app.data.local

import androidx.room.TypeConverter
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.LogEventType
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.RepeatRule
import com.time2text.app.domain.model.TemplateCategory

class RoomConverters {

    @TypeConverter
    fun fromPlatform(value: MessagingPlatform): String = value.name

    @TypeConverter
    fun toPlatform(value: String): MessagingPlatform = MessagingPlatform.valueOf(value)

    @TypeConverter
    fun fromStatus(value: MessageStatus): String = value.name

    @TypeConverter
    fun toStatus(value: String): MessageStatus = MessageStatus.valueOf(value)

    @TypeConverter
    fun fromDeliveryMode(value: DeliveryMode): String = value.name

    @TypeConverter
    fun toDeliveryMode(value: String): DeliveryMode = DeliveryMode.valueOf(value)

    @TypeConverter
    fun fromRepeatRule(value: RepeatRule): String = value.name

    @TypeConverter
    fun toRepeatRule(value: String): RepeatRule = RepeatRule.valueOf(value)

    @TypeConverter
    fun fromTemplateCategory(value: TemplateCategory): String = value.name

    @TypeConverter
    fun toTemplateCategory(value: String): TemplateCategory = TemplateCategory.valueOf(value)

    @TypeConverter
    fun fromLogEventType(value: LogEventType): String = value.name

    @TypeConverter
    fun toLogEventType(value: String): LogEventType = LogEventType.valueOf(value)
}

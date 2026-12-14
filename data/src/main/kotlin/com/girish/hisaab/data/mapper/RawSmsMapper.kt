package com.girish.hisaab.data.mapper

import com.girish.hisaab.data.db.entity.RawSmsEntity
import com.girish.hisaab.domain.model.MessageType
import com.girish.hisaab.domain.model.ParseStatus
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.SmsOrigin
import java.time.Instant

internal fun RawSms.toEntity() = RawSmsEntity(
    id = id,
    identityHash = identityHash,
    senderRaw = senderRaw,
    senderCore = senderCore,
    body = body,
    smscAt = smscAt.toEpochMilli(),
    receivedAt = receivedAt.toEpochMilli(),
    subId = subId,
    parseStatus = parseStatus.name,
    messageType = messageType?.name,
    parserVersion = parserVersion,
    origin = origin.name,
    txnId = txnId,
)

internal fun RawSmsEntity.toDomain() = RawSms(
    id = id,
    identityHash = identityHash,
    senderRaw = senderRaw,
    senderCore = senderCore,
    body = body,
    smscAt = Instant.ofEpochMilli(smscAt),
    receivedAt = Instant.ofEpochMilli(receivedAt),
    subId = subId,
    origin = SmsOrigin.valueOf(origin),
    parseStatus = ParseStatus.valueOf(parseStatus),
    messageType = messageType?.let(MessageType::valueOf),
    parserVersion = parserVersion,
    txnId = txnId,
)

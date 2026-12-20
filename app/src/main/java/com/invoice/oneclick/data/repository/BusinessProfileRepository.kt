package com.invoice.oneclick.data.repository

import com.invoice.oneclick.data.local.dao.BusinessProfileDao
import com.invoice.oneclick.data.local.entity.BusinessProfileEntity
import com.invoice.oneclick.domain.model.BusinessProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BusinessProfileRepository(private val dao: BusinessProfileDao) {
    val businessProfile: Flow<BusinessProfile?> = dao.getBusinessProfile().map { entity ->
        entity?.toDomain()
    }

    suspend fun getBusinessProfileDirect(): BusinessProfile? {
        return dao.getBusinessProfileDirect()?.toDomain()
    }

    suspend fun saveBusinessProfile(profile: BusinessProfile) {
        dao.insertOrUpdate(BusinessProfileEntity.fromDomain(profile))
    }
}

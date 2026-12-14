package com.lumen.music.domain.releases

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.MusicUpdate
import com.lumen.music.domain.model.UpdateKind
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class UpdateAgeTest {
    private val now = Instant.parse("2026-12-14T10:00:00Z")

    private fun age(
        created: String,
        zone: ZoneId = ZoneOffset.UTC,
    ) = UpdateAge.of(Instant.parse(created).toEpochMilli(), now, zone)

    private fun update(
        id: Long,
        created: String,
        read: Boolean = true,
    ) = MusicUpdate(id, UpdateKind.Album, "T$id", "P", null, null, 0, Instant.parse(created).toEpochMilli(), read)

    @Test
    fun given_timestamps_when_aged_then_usesTheCoarsestUsefulUnit() {
        assertThat(age("2026-12-14T09:59:30Z")).isEqualTo(UpdateAge.JustNow)
        assertThat(age("2026-12-14T10:05:00Z")).isEqualTo(UpdateAge.JustNow)
        assertThat(age("2026-12-14T09:18:00Z")).isEqualTo(UpdateAge.Minutes(42))
        assertThat(age("2026-12-14T07:30:00Z")).isEqualTo(UpdateAge.Hours(2))
        assertThat(age("2026-12-13T23:59:00Z")).isEqualTo(UpdateAge.Yesterday)
        assertThat(age("2026-12-08T10:00:00Z")).isEqualTo(UpdateAge.Weekday(DayOfWeek.TUESDAY))
        assertThat(age("2026-12-07T10:00:00Z")).isEqualTo(UpdateAge.OnDate(LocalDate.parse("2026-12-07")))
    }

    @Test
    fun given_localMidnightPassed_when_aged_then_followsTheLocalDay() {
        assertThat(age("2026-12-13T19:00:00Z", ZoneId.of("Asia/Kolkata"))).isEqualTo(UpdateAge.Hours(15))
        assertThat(age("2026-12-13T19:00:00Z")).isEqualTo(UpdateAge.Yesterday)
    }

    @Test
    fun given_updates_when_grouped_then_todayAndEarlierNewestFirst() {
        val sections =
            UpdateSections.of(
                listOf(
                    update(1, "2026-12-10T10:00:00Z"),
                    update(2, "2026-12-14T08:00:00Z"),
                    update(3, "2026-12-14T08:00:00Z", read = false),
                ),
                now,
                ZoneOffset.UTC,
            )

        assertThat(sections.today.map { it.update.id }).containsExactly(3L, 2L).inOrder()
        assertThat(sections.earlier.map { it.update.id }).containsExactly(1L)
        assertThat(sections.hasUnread).isTrue()
        assertThat(UpdateSections.of(emptyList(), now, ZoneOffset.UTC).isEmpty).isTrue()
    }
}

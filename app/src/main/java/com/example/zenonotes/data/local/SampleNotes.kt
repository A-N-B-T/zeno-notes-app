package com.example.zenonotes.data.local

import java.util.UUID

object SampleNotes {
    fun create(nowMillis: Long = System.currentTimeMillis()): List<NoteEntity> {
        val minute = 60_000L
        val hour = 60 * minute
        val day = 24 * hour

        return listOf(
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Morning Reflections",
                content = "Quiet coffee before the city wakes up. Keep today centered on two meaningful tasks rather than ten reactive ones.\n\nNotice what creates calm momentum and protect the first ninety minutes.",
                colorKey = "default",
                isPinned = true,
                sortOrder = 0,
                createdAt = nowMillis - 3 * day,
                updatedAt = nowMillis - 14 * minute,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Weekly Priorities",
                content = "• Finish Zeno Room + Compose milestone\n• Book dentist appointment for Thursday\n• Return library books before Friday\n• Plan Sunday trail run with Alex",
                colorKey = "default",
                isPinned = true,
                sortOrder = 1,
                createdAt = nowMillis - 2 * day,
                updatedAt = nowMillis - 42 * minute,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Espresso Dial-In",
                content = "Washed Ethiopia Guji — 18.2g in, 40g out in 29 seconds at 93°C. Floral jasmine aroma with a clean peach sweetness.",
                colorKey = "default",
                isPinned = false,
                sortOrder = 2,
                createdAt = nowMillis - 5 * day,
                updatedAt = nowMillis - 2 * hour,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Reading List",
                content = "1. Meditations — Marcus Aurelius\n2. The Timeless Way of Building — Christopher Alexander\n3. Designing Calm Technology — Amber Case\n4. Four Thousand Weeks — Oliver Burkeman",
                colorKey = "default",
                isPinned = false,
                sortOrder = 3,
                createdAt = nowMillis - 6 * day,
                updatedAt = nowMillis - 5 * hour,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Weekend Packing",
                content = "Thermos, wool beanie, field notebook, fountain pen, headlamp, trail map, and film camera with two rolls of 400 ISO.",
                colorKey = "default",
                isPinned = false,
                sortOrder = 4,
                createdAt = nowMillis - 4 * day,
                updatedAt = nowMillis - day,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Roasted Tomato Soup",
                content = "Roast 1 kg ripe plum tomatoes, one halved head of garlic, and a yellow onion with olive oil, thyme, and flaky salt at 210°C for 35 minutes.\n\nBlend smooth with warm vegetable stock, a splash of heavy cream, and fresh basil leaves. Serve with toasted sourdough.",
                colorKey = "default",
                isPinned = false,
                sortOrder = 5,
                createdAt = nowMillis - 7 * day,
                updatedAt = nowMillis - day - 3 * hour,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Studio Architecture Notes",
                content = "Keep every surface tactile and quiet. Unbleached paper tiers separate hierarchy without noisy borders, while Newsreader headings and Lato prose let long thoughts breathe comfortably on mobile.",
                colorKey = "default",
                isPinned = false,
                sortOrder = 6,
                createdAt = nowMillis - 8 * day,
                updatedAt = nowMillis - 2 * day,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Grocery Run",
                content = "Sourdough loaf, oat milk, honeycrisp apples, baby spinach, chickpeas, lemons, smoked paprika, dark chocolate 75%.",
                colorKey = "default",
                isPinned = false,
                sortOrder = 7,
                createdAt = nowMillis - 3 * day,
                updatedAt = nowMillis - 3 * day,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Kyoto Autumn Itinerary",
                content = "Day 1: Philosopher's Path early morning walk, Nanzen-ji aqueduct, matcha stop near Ginkaku-ji.\nDay 2: Arashiyama bamboo grove at 6:30 AM, Otagi Nenbutsu-ji moss statues, riverside dinner in Pontocho.",
                colorKey = "default",
                isPinned = false,
                sortOrder = 8,
                createdAt = nowMillis - 11 * day,
                updatedAt = nowMillis - 4 * day,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Quote to Remember",
                content = "\"Simplicity is about subtracting the obvious and adding the meaningful.\" — John Maeda",
                colorKey = "default",
                isPinned = false,
                sortOrder = 9,
                createdAt = nowMillis - 14 * day,
                updatedAt = nowMillis - 6 * day,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Desk Setup Refresh",
                content = "Swap harsh overhead bulb for a 2700K warm desk lamp, route USB-C dock cables underneath the walnut shelf, and add a small ceramic tray for daily pocket items.",
                colorKey = "default",
                isPinned = false,
                sortOrder = 10,
                createdAt = nowMillis - 16 * day,
                updatedAt = nowMillis - 8 * day,
            ),
            NoteEntity(
                id = UUID.randomUUID().toString(),
                title = "Gift Ideas",
                content = "Mom: linen apron or ceramic teapot.\nSam: hardcover photo book on Japanese joinery.\nNora: fountain pen ink set (warm sepia + forest green).",
                colorKey = "default",
                isPinned = false,
                sortOrder = 11,
                createdAt = nowMillis - 18 * day,
                updatedAt = nowMillis - 10 * day,
            ),
        )
    }
}

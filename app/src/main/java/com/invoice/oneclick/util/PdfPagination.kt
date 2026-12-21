package com.invoice.oneclick.util

/**
 * Splits invoice line items across A4 pages. Pure logic, so it is unit tested.
 */
object PdfPagination {

    /**
     * @param itemCount number of line items
     * @param firstPageRows rows that fit on page 1 below the header
     * @param otherPageRows rows that fit on a continuation page
     * @param summaryRows rows' worth of space the totals + notes block needs on the last page
     * @return number of items on each page; the last page always has room for the summary.
     *         Pages can hold 0 items (summary pushed alone to a new page).
     */
    fun split(itemCount: Int, firstPageRows: Int, otherPageRows: Int, summaryRows: Int): List<Int> {
        require(firstPageRows > summaryRows && otherPageRows > summaryRows) { "page too small for summary" }
        val pages = mutableListOf<Int>()
        var remaining = itemCount
        var capacity = firstPageRows
        while (true) {
            if (remaining + summaryRows <= capacity) {
                pages += remaining
                return pages
            }
            val take = minOf(remaining, capacity)
            pages += take
            remaining -= take
            capacity = otherPageRows
        }
    }
}

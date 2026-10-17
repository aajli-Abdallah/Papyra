package com.aajli.pdfreader.core

/**
 * "Scroll the reader to [page]" request. [y] = vertical position on the page (0..1), used by search hits.
 * A new object = a new request. Search and Go-to-page both produce it; the reader consumes it.
 */
class Jump(val page: Int, val y: Float = 0f)

package top.role.android.ui.chart.runtime

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * 数值轴范围及实际刻度。
 *
 * 不包含任何屏幕坐标或绘制信息。
 */
internal data class ChartNumericRange(
    val minimum: Double,
    val maximum: Double,
    val step: Double,
    val ticks: List<Double>,
) {
    val span: Double
        get() = maximum - minimum
}

/**
 * 数值轴范围计算策略。
 */
internal enum class ChartAxisPolicy {

    // 折线等图表，根据实际数据选择范围。
    Adaptive,

    // 柱状图、面积图等需要包含零基线。
    ZeroBaseline,

    // 散点图等需要在数据两侧保留空间。
    Padded,
}

/**
 * 公共数值轴计算器。
 *
 * 负责范围、自然步长及刻度序列。
 * 不负责坐标映射、标签格式及具体绘制。
 */
internal object ChartAxisCalculator {

    fun calculate(
        values: List<Double>,
        policy: ChartAxisPolicy = ChartAxisPolicy.Adaptive,
        targetTickCount: Int = 5,
        percentage: Boolean = false,
    ): ChartNumericRange {

        val finite = values.filter { it.isFinite() }

        val low = finite.minOrNull()
        val high = finite.maxOrNull()

        if (low == null || high == null) {

            return make(
                low = 0.0,
                high = 1.0,
                step = if (policy == ChartAxisPolicy.Padded) {
                    0.25
                } else {
                    1.0
                },
            )
        }

        // MARK: Percentage

        /*
         * 百分比数据确实处于 0...100 时，
         * 使用固定范围。
         *
         * 超过 100 或存在负值时，
         * 继续采用普通数值范围计算。
         */

        if (
            percentage &&
            low >= 0.0 &&
            high <= 100.0
        ) {

            return make(
                low = 0.0,
                high = 100.0,
                step = 25.0,
            )
        }

        // MARK: All Zero

        if (low == 0.0 && high == 0.0) {

            return make(
                low = -1.0,
                high = 1.0,
                step = 1.0,
            )
        }

        val count = targetTickCount.coerceIn(2, 20)

        val intervals = (count - 1).toDouble()

        val span = high - low

        if (!span.isFinite()) {

            return make(
                low = low,
                high = high,
                step = max(abs(low), abs(high)),
            )
        }

        var lower = low
        var upper = high

        // MARK: Padded Range

        if (policy == ChartAxisPolicy.Padded) {

            val padding = if (span == 0.0) {

                max(abs(high) * 0.1, 1.0)

            } else {

                span * 0.08
            }

            lower -= padding
            upper += padding

            // MARK: Positive and Negative

        } else if (low < 0.0 && high > 0.0) {

            val bound = max(abs(low), abs(high))

            val step = niceStep(
                bound / intervals * 2.0
            )

            val rounded = ceil(bound / step) * step

            if (rounded.isFinite()) {

                return make(
                    low = -rounded,
                    high = rounded,
                    step = step,
                )
            }

            return make(
                low = low,
                high = high,
                step = bound,
            )

            // MARK: Single Side Range

        } else {

            val padding = if (span == 0.0) {

                max(
                    abs(high) * 0.1,
                    java.lang.Double.MIN_NORMAL,
                )

            } else {

                span * 0.12
            }

            if (low >= 0.0) {

                val includesZero =
                    policy == ChartAxisPolicy.ZeroBaseline ||
                            low <= span * 0.5 ||
                            low / high <= 0.25

                lower = if (includesZero) {

                    0.0

                } else {

                    max(0.0, low - padding)
                }

                upper = high + padding

            } else {

                val includesZero =
                    policy == ChartAxisPolicy.ZeroBaseline ||
                            abs(high) <= span * 0.5 ||
                            abs(high / low) <= 0.25

                lower = low - padding

                upper = if (includesZero) {

                    0.0

                } else {

                    min(0.0, high + padding)
                }
            }
        }

        // MARK: Range Validation

        if (!lower.isFinite()) {
            lower = low
        }

        if (!upper.isFinite()) {
            upper = high
        }

        if (lower >= upper) {

            lower = Math.nextDown(low)
                .takeIf { it.isFinite() }
                ?: low

            upper = Math.nextUp(high)
                .takeIf { it.isFinite() }
                ?: high
        }

        // MARK: Nice Range

        val step = niceStep(
            upper / intervals -
                    lower / intervals
        )

        var bottom = floor(lower / step) * step

        var top = ceil(upper / step) * step

        if (!bottom.isFinite()) {
            bottom = lower
        }

        if (!top.isFinite()) {
            top = upper
        }

        if (policy != ChartAxisPolicy.Padded) {

            if (low >= 0.0) {
                bottom = max(0.0, bottom)
            }

            if (high <= 0.0) {
                top = min(0.0, top)
            }
        }

        if (bottom >= top) {

            return make(
                low = lower,
                high = upper,
                step = step,
            )
        }

        return make(
            low = bottom,
            high = top,
            step = step,
        )
    }

    // MARK: - Nice Step

    /**
     * 使用 1、2、5、10 的自然刻度体系。
     */
    fun niceStep(
        value: Double,
    ): Double {

        if (
            !value.isFinite() ||
            value <= 0.0
        ) {
            return 1.0
        }

        val magnitude = 10.0.pow(
            floor(log10(value))
        )

        if (
            magnitude <= 0.0 ||
            !magnitude.isFinite()
        ) {
            return value
        }

        val fraction = value / magnitude

        val factor = when {

            fraction <= 1.0 -> 1.0

            fraction <= 2.0 -> 2.0

            fraction <= 5.0 -> 5.0

            else -> 10.0
        }

        val result = factor * magnitude

        return result.takeIf {
            it.isFinite() && it > 0.0
        } ?: value
    }

    // MARK: - Build Range

    private fun make(
        low: Double,
        high: Double,
        step: Double,
    ): ChartNumericRange {

        if (
            !low.isFinite() ||
            !high.isFinite() ||
            low >= high
        ) {

            return ChartNumericRange(
                minimum = 0.0,
                maximum = 1.0,
                step = 1.0,
                ticks = listOf(0.0, 1.0),
            )
        }

        val safeStep = step.takeIf {
            it.isFinite() && it > 0.0
        } ?: 1.0

        val ticks = buildList {

            add(normalizeZero(low))

            /*
             * 限制循环次数，避免极端数值
             * 或浮点精度问题导致无限循环。
             */

            for (index in 1..200) {

                val value =
                    low + index.toDouble() * safeStep

                if (
                    !value.isFinite() ||
                    value >= high ||
                    value <= last()
                ) {
                    break
                }

                if (
                    high - value <=
                    max(abs(high), abs(value)) * 1e-14
                ) {
                    break
                }

                val tick = if (
                    abs(value) < safeStep * 1e-12
                ) {
                    0.0
                } else {
                    value
                }

                if (tick > last() && tick < high) {
                    add(tick)
                }
            }

            add(normalizeZero(high))
        }

        return ChartNumericRange(
            minimum = normalizeZero(low),
            maximum = normalizeZero(high),
            step = safeStep,
            ticks = ticks,
        )
    }

    private fun normalizeZero(
        value: Double,
    ): Double {

        return if (value == 0.0) {
            0.0
        } else {
            value
        }
    }
}
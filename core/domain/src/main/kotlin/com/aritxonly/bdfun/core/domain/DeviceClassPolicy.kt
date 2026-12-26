package com.aritxonly.bdfun.core.domain

/**
 * 设备尺寸分类。
 *
 * 用旋转前后都不变的 `smallestScreenWidthDp` 判断，不能拿旋转后的 `screenWidthDp`：
 * 直板机横屏也会超过 600dp，那会把手机误判成平板并进入宽屏分栏。
 *
 * 下界取 595dp：Android 的 sw600dp 是官方边界，但部分小尺寸平板实际上报
 * 595~599dp。留 5dp 容差让这类设备可以旋转并进入平板布局；普通手机仍远低于该值。
 */
const val TabletSmallestWidthDp = 595

fun isTabletDevice(smallestWidthDp: Int): Boolean =
    smallestWidthDp >= TabletSmallestWidthDp

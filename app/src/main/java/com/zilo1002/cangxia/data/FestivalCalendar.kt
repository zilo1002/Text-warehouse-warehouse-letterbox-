package com.zilo1002.cangxia.data

import androidx.annotation.StringRes
import com.zilo1002.cangxia.R
import java.time.LocalDate

/**
 * 2.5.1.2 festival / solar-term name for a date, shown beside the timeline date header
 * (「4月20日 谷雨」). Pure rules, unit-tested; the only display use is [festivalOn].
 *
 * Priority when several land on one day: lunar festivals first, then fixed Gregorian
 * festivals, then the current solar term (any day has one, so exactly one name is returned
 * for Gregorian years the lunar table cannot cover). Solar terms are month/day intervals
 * whose start dates drift by about a day from year to year (leap years, the exact astronomical
 * moment), so this table is the common-year convention, not an astronomical calculation —
 * a term may be a day early or late in a given year. Lunar festivals come from a verified
 * 1900–2099 table (one row per year, MMDD for 春节/元宵/端午/七夕/中秋/重阳); outside it,
 * lunar names are simply not shown rather than guessed.
 */
enum class Festival(@StringRes val labelRes: Int) {
    XIAOHAN(R.string.festival_xiaohan),
    DAHAN(R.string.festival_dahan),
    LICHUN(R.string.festival_lichun),
    YUSHUI(R.string.festival_yushui),
    JINGZHE(R.string.festival_jingzhe),
    CHUNFEN(R.string.festival_chunfen),
    QINGMING(R.string.festival_qingming),
    GUYU(R.string.festival_guyu),
    LIXIA(R.string.festival_lixia),
    XIAOMAN(R.string.festival_xiaoman),
    MANGZHONG(R.string.festival_mangzhong),
    XIAZHI(R.string.festival_xiazhi),
    XIAOSHU(R.string.festival_xiaoshu),
    DASHU(R.string.festival_dashu),
    LIQIU(R.string.festival_liqiu),
    CHUSHU(R.string.festival_chushu),
    BAILU(R.string.festival_bailu),
    QIUFEN(R.string.festival_qiufen),
    HANLU(R.string.festival_hanlu),
    SHUANGJIANG(R.string.festival_shuangjiang),
    LIDONG(R.string.festival_lidong),
    XIAOXUE(R.string.festival_xiaoxue),
    DAXUE(R.string.festival_daxue),
    DONGZHI(R.string.festival_dongzhi),
    YUANDAN(R.string.festival_yuandan),
    QINGRENJIE(R.string.festival_qingrenjie),
    FUNUJIE(R.string.festival_funujie),
    ZHISHUJIE(R.string.festival_zhishujie),
    YURENJIE(R.string.festival_yurenjie),
    LAODONGJIE(R.string.festival_laodongjie),
    QINGNIANJIE(R.string.festival_qingnianjie),
    ERTONGJIE(R.string.festival_ertongjie),
    JIANDANGJIE(R.string.festival_jiandangjie),
    JIANJUNJIE(R.string.festival_jianjunjie),
    JIAOSHIJIE(R.string.festival_jiaoshijie),
    GUOQINGJIE(R.string.festival_guoqingjie),
    SHENGDANJIE(R.string.festival_shengdanjie),
    CHUNJIE(R.string.festival_chunjie),
    YUANXIAO(R.string.festival_yuanxiao),
    DUANWU(R.string.festival_duanwu),
    QIXI(R.string.festival_qixi),
    ZHONGQIU(R.string.festival_zhongqiu),
    CHONGYANG(R.string.festival_chongyang)
}

object FestivalCalendar {
    private val solarTerms: List<Pair<Int, Festival>> = listOf(
        105 to Festival.XIAOHAN,
        120 to Festival.DAHAN,
        204 to Festival.LICHUN,
        219 to Festival.YUSHUI,
        305 to Festival.JINGZHE,
        320 to Festival.CHUNFEN,
        405 to Festival.QINGMING,
        420 to Festival.GUYU,
        505 to Festival.LIXIA,
        521 to Festival.XIAOMAN,
        605 to Festival.MANGZHONG,
        621 to Festival.XIAZHI,
        707 to Festival.XIAOSHU,
        722 to Festival.DASHU,
        807 to Festival.LIQIU,
        823 to Festival.CHUSHU,
        907 to Festival.BAILU,
        923 to Festival.QIUFEN,
        1008 to Festival.HANLU,
        1023 to Festival.SHUANGJIANG,
        1107 to Festival.LIDONG,
        1122 to Festival.XIAOXUE,
        1207 to Festival.DAXUE,
        1221 to Festival.DONGZHI,
    )

    private val fixedFestivals: Map<Int, Festival> = mapOf(
        101 to Festival.YUANDAN,
        214 to Festival.QINGRENJIE,
        308 to Festival.FUNUJIE,
        312 to Festival.ZHISHUJIE,
        401 to Festival.YURENJIE,
        501 to Festival.LAODONGJIE,
        504 to Festival.QINGNIANJIE,
        601 to Festival.ERTONGJIE,
        701 to Festival.JIANDANGJIE,
        801 to Festival.JIANJUNJIE,
        910 to Festival.JIAOSHIJIE,
        1001 to Festival.GUOQINGJIE,
        1225 to Festival.SHENGDANJIE,
    )

    private val lunarFestivals: List<Festival> = listOf(Festival.CHUNJIE, Festival.YUANXIAO, Festival.DUANWU, Festival.QIXI, Festival.ZHONGQIU, Festival.CHONGYANG)

    /** One row per year 1900..2099: six MMDD values (month*100+day) — 春节、元宵、端午、七夕、中秋、重阳. */
    private const val LUNAR_TABLE = """131,214,601,801,908,1031
219,305,620,820,927,1020
208,222,610,810,916,1010
129,212,531,829,1005,1028
216,301,618,817,924,1017
204,218,607,807,913,1007
125,208,626,826,1002,1026
213,227,615,815,922,1015
202,216,603,803,910,1003
122,205,622,822,928,1022
210,224,611,811,918,1011
130,213,601,830,1006,1030
218,303,619,819,925,1018
206,220,609,808,915,1008
126,209,529,827,1004,1027
214,228,617,817,923,1017
203,217,605,805,912,1005
123,206,623,824,930,1024
211,225,613,813,919,1013
201,215,602,802,1008,1101
220,305,620,820,926,1020
208,222,610,810,916,1009
128,211,531,829,1005,1028
216,302,618,818,925,1018
205,219,606,807,913,1007
124,207,625,825,1002,1026
213,227,614,814,921,1015
202,216,604,804,910,1004
123,206,622,821,928,1021
210,224,611,811,917,1011
130,213,601,830,1006,1030
217,303,620,820,926,1019
206,220,608,808,915,1008
126,209,528,827,1004,1027
214,228,616,816,923,1016
204,218,605,805,912,1006
124,207,623,823,930,1023
211,225,613,812,919,1012
131,214,602,802,1008,1031
219,305,621,821,927,1021
208,222,610,810,916,1009
127,210,530,829,1005,1028
215,301,618,818,924,1018
205,219,607,807,914,1007
125,208,625,825,1001,1025
213,227,614,814,920,1014
202,216,604,803,910,1003
122,205,623,822,929,1022
210,224,611,811,917,1011
129,212,601,801,1006,1030
217,303,619,820,926,1019
206,220,609,809,915,1009
127,210,528,826,1003,1027
214,228,615,816,922,1016
203,217,605,805,911,1005
124,207,624,824,930,1024
212,226,613,812,919,1012
131,214,602,802,908,1031
218,304,621,821,927,1021
208,222,610,810,917,1010
128,211,529,828,1005,1028
215,301,617,817,924,1018
205,219,606,806,913,1007
125,208,625,825,1002,1025
213,227,614,814,920,1014
202,216,604,803,910,1003
121,204,623,822,929,1022
209,223,612,812,918,1012
130,213,531,731,1006,1030
217,303,619,819,926,1019
206,220,608,808,915,1008
127,210,528,827,1003,1027
215,229,615,815,922,1015
203,217,605,805,911,1004
123,206,624,824,930,1023
211,225,614,813,920,1013
131,214,602,802,908,1031
218,304,621,821,927,1021
207,221,610,810,917,1010
128,211,530,829,1005,1029
216,301,617,817,923,1017
205,219,606,806,912,1006
125,208,625,825,1001,1025
213,227,615,815,921,1014
202,216,604,803,910,1003
220,306,622,822,929,1022
209,223,611,812,918,1012
129,212,531,830,1007,1031
217,302,618,818,925,1019
206,220,608,808,914,1008
127,210,528,826,1003,1026
215,301,616,816,922,1016
204,218,605,805,911,1004
123,206,624,824,930,1023
210,224,613,813,920,1013
131,214,602,802,909,1101
219,304,620,820,927,1020
207,221,609,809,916,1010
128,211,530,828,1005,1028
216,302,618,817,924,1017
205,219,606,806,912,1006
124,207,625,825,1001,1025
212,226,615,815,921,1014
201,215,604,804,911,1004
122,205,622,822,928,1022
209,223,611,811,918,1011
129,212,531,731,1006,1030
218,304,619,819,925,1019
207,221,608,807,914,1007
126,209,528,826,1003,1026
214,228,616,816,922,1016
203,217,606,806,912,1005
123,206,623,823,930,1023
210,224,612,813,919,1013
131,214,602,802,908,1002
219,305,620,820,927,1021
208,222,609,809,915,1009
128,211,530,828,1004,1028
216,302,618,817,924,1017
205,219,607,807,913,1007
125,208,625,825,1001,1025
212,226,614,814,921,1014
201,215,603,804,910,1004
122,205,622,822,929,1023
210,224,610,810,917,1011
129,212,531,829,1006,1029
217,303,619,819,925,1018
206,220,609,808,915,1008
126,209,528,826,1003,1026
213,227,616,816,922,1016
203,217,605,805,912,1005
123,206,624,824,1001,1024
211,225,612,812,919,1012
131,214,601,801,908,1001
219,305,620,820,927,1020
208,222,610,810,916,1009
128,211,530,828,1004,1027
215,301,618,817,924,1017
204,218,607,807,913,1007
124,207,527,826,1002,1026
212,226,614,814,920,1014
201,215,603,803,910,1003
122,205,622,822,928,1022
210,224,611,811,917,1011
130,213,531,731,1005,1029
217,303,619,819,925,1018
206,220,608,808,915,1008
126,209,529,827,1004,1027
214,228,615,816,922,1016
202,216,604,805,911,1005
123,206,623,823,930,1024
211,225,613,812,919,1013
201,215,601,801,907,1030
219,305,620,820,926,1020
208,222,610,810,916,1009
128,211,530,829,1005,1028
215,229,617,817,924,1017
204,218,606,806,913,1006
124,207,625,825,1002,1025
212,226,614,814,921,1014
202,216,603,802,909,1002
121,204,622,821,928,1021
209,223,611,811,917,1011
129,212,601,801,1006,1030
217,302,619,819,925,1018
205,219,608,808,915,1008
126,209,528,827,1003,1027
214,228,616,816,923,1016
203,217,604,804,911,1004
123,206,623,823,929,1023
211,225,613,812,919,1012
131,214,602,802,908,1031
219,304,620,820,926,1020
207,221,610,810,916,1009
127,210,530,828,1005,1028
215,301,617,818,924,1018
205,219,606,806,912,1006
124,207,624,824,1001,1025
212,226,614,814,920,1014
202,216,604,803,910,1003
122,205,622,821,928,1021
209,223,611,811,917,1011
129,212,601,731,1006,1030
217,303,619,819,926,1019
206,220,607,808,914,1008
126,209,527,826,1003,1027
214,228,615,815,922,1016
203,217,605,805,911,1005
124,207,623,823,929,1022
210,224,613,812,918,1012
130,213,602,802,908,1031
218,304,621,821,927,1021
207,221,609,809,916,1009
127,210,529,828,1005,1028
215,301,617,817,924,1017
205,219,606,806,913,1006
125,208,624,824,930,1024
212,226,614,813,920,1013
201,215,604,803,909,1003
121,204,623,822,929,1022"""

    private val lunarRows: List<List<Int>> by lazy {
        LUNAR_TABLE.lines().map { row -> row.split(",").mapNotNull { it.trim().toIntOrNull() } }
    }

    /** The festival/term name for [date], or null only when no rule names the day (no solar term
     *  outside its intervals is impossible: the last term covers the year wrap). */
    fun festivalOn(date: LocalDate): Festival? {
        val mmdd = date.monthValue * 100 + date.dayOfMonth
        if (date.year in 1900..2099) {
            val row = lunarRows.getOrNull(date.year - 1900).orEmpty()
            val lunarIndex = row.indexOf(mmdd)
            if (lunarIndex in lunarFestivals.indices) return lunarFestivals[lunarIndex]
        }
        fixedFestivals[mmdd]?.let { return it }
        var current = Festival.DONGZHI
        for ((start, festival) in solarTerms) {
            if (mmdd >= start) current = festival else break
        }
        return current
    }
}

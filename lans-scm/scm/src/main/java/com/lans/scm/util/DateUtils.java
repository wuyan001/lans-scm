package com.lans.scm.util;

import cn.hutool.core.date.DateUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateUtils {
    public static Date subMin(int min){
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.MINUTE, -min);// 减去分钟数
        Date nowTime = cal.getTime();
        return nowTime;
    }

    public static Date addMin(int min){
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.MINUTE, min);// 加分钟数
        Date nowTime = cal.getTime();
        return nowTime;
    }

    public static Date subDay(int day){
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DAY_OF_MONTH, -day);// 减去天数
        Date nowTime = cal.getTime();
        return nowTime;
    }

    public static Date addDay(int day){
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DAY_OF_MONTH, day);// 加天数
        Date nowTime = cal.getTime();
        return nowTime;
    }

    public static Date getCurrentZero(){
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    /**
     * 往前推day天数
     * @param day
     * @return
     */
    public static Date getCurrentZero(int day){
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_MONTH,-day);
        return c.getTime();
    }

    //获取指定日期的凌晨到下个凌晨时间
    public static Date[] getBeginEnd(int day){
        Date begin = getCurrentZero(day);

        Date[] dates = {getCurrentZero(day),getCurrentZero(day-1)};

        return dates;
    }
    public static String format(Date date) {
        return DateUtil.format(date,"yyyy-MM-dd HH:mm:ss");
    }
    public static String format_ymd(Date date) {
        return DateUtil.format(date,"yyyy-MM-dd");
    }
    public static String format_ymd2(Date date) {
        return DateUtil.format(date,"yyyy-MM-dd HH:mm:ss");
    }

    public static Date string2date(String date) {
        SimpleDateFormat format = new  SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
        try {
          return   format.parse(date);
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }
    }
    public static Date string2date2(String date) {
        SimpleDateFormat format = new  SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA);
        try {
            return   format.parse(date);
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }
    }
    public static String date2string2(Date date) {
        if (date == null) return "";
        SimpleDateFormat format = new  SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA);
       return   format.format(date);
    }

    public static String date2string3(Date date) {
        if (date == null) return "";
        SimpleDateFormat format = new  SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
        return   format.format(date);
    }
    public static String date2string4(Date date) {
        if (date == null) return "";
        SimpleDateFormat format = new  SimpleDateFormat("MM-dd", Locale.CHINA);
        return   format.format(date);
    }

    public static String date2string5(Date date) {
        if (date == null) return "";
        SimpleDateFormat format = new  SimpleDateFormat("yyyy年MM月dd日", Locale.CHINA);
        return   format.format(date);
    }
    public  static String get_hms(){
        SimpleDateFormat format = new  SimpleDateFormat("yyyyMMddHHmmss", Locale.CHINA);
        return format.format(new Date());
    }
    public  static String get_hms2(){
        SimpleDateFormat format = new  SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA);
        return format.format(new Date());
    }
//    public static String convertToDaysHoursMinutes(BigDecimal totalHours) {
    public static String convertToDaysHoursMinutes(BigDecimal totalMinutes) {
        // 1. 将分钟转换为小时（带小数）
        BigDecimal totalHours = totalMinutes.divide(new BigDecimal(60), 10, RoundingMode.HALF_UP);



        BigDecimal days = totalHours.divide(new BigDecimal(24), 0, RoundingMode.DOWN);
        BigDecimal remainingHours = totalHours.remainder(new BigDecimal(24));
        BigDecimal minutes = remainingHours.remainder(BigDecimal.ONE)
                .multiply(new BigDecimal(60))
                .setScale(0, RoundingMode.HALF_UP);
        BigDecimal hours = remainingHours.setScale(0, RoundingMode.DOWN);

        return String.format("%s天%s小时%s分钟", days, hours, minutes);
    }
    public static BigDecimal calBetweenHours(Date start, Date end) {
        LocalDateTime localDateTime_start = start.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        LocalDateTime localDateTime_end = end.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
//        double workHours = Duration.between(localDateTime_start, localDateTime_end).toMinutes() / 60.0;//工时
        double workHours = Duration.between(localDateTime_start, localDateTime_end).toMinutes();//工时--分钟
        BigDecimal workHours_b = new BigDecimal(Double.toString(workHours)).setScale(2, RoundingMode.HALF_UP);
        return workHours_b;
    }

    public  static String getToday(){
        SimpleDateFormat format = new  SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
        return format.format(new Date());
    }

    public  static String get_ymd(){
        SimpleDateFormat format = new  SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
        return format.format(new Date());
    }



}

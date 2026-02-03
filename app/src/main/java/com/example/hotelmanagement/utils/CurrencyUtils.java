package com.example.hotelmanagement.utils;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Utility class for currency formatting
 */
public class CurrencyUtils {
    
    /**
     * Format a double value to Indian Rupees
     * @param amount Amount to format
     * @return Formatted amount with Rupee symbol
     */
    public static String formatToRupees(double amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        return format.format(amount);
    }
    
    /**
     * Format a double value to Indian Rupees without the symbol
     * @param amount Amount to format
     * @return Formatted amount without Rupee symbol
     */
    public static String formatToRupeesWithoutSymbol(double amount) {
        NumberFormat format = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(amount);
    }
    
    /**
     * Calculate percentage change between two values
     * @param oldValue Previous value
     * @param newValue Current value
     * @return Percentage change as a formatted string with + or - sign
     */
    public static String calculatePercentageChange(double oldValue, double newValue) {
        if (oldValue == 0) {
            return newValue > 0 ? "+∞%" : "0%";
        }
        
        double percentChange = ((newValue - oldValue) / oldValue) * 100;
        String sign = percentChange >= 0 ? "+" : "";
        return sign + String.format("%.1f", percentChange) + "%";
    }
    
    /**
     * Format a large number with K, M, B suffixes
     * @param value Number to format
     * @return Formatted number with appropriate suffix
     */
    public static String formatLargeNumber(double value) {
        if (value < 1000) {
            return String.format("%.0f", value);
        } else if (value < 1000000) {
            return String.format("%.1fK", value / 1000);
        } else if (value < 1000000000) {
            return String.format("%.1fM", value / 1000000);
        } else {
            return String.format("%.1fB", value / 1000000000);
        }
    }
} 
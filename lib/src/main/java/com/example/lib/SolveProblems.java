package com.example.lib;

public class SolveProblems {

    public static void main(String[] args) {
        int[] arr = {0,1,0,2,1,0,1,3,2,1,2,1};
        System.out.println(rainWater(arr));
    }
//Example:
//Input: s = "A man, a plan, a canal: Panama"
//Output: true
//
//Input: s = "race a car"
//Output: false

    static boolean validPalm(String s){
        int st = 0,end = s.length()-1;
        while (st<=end){
            while(st<end && !Character.isLetterOrDigit(s.charAt(st)))st++;
            while(st<end && !Character.isLetterOrDigit(s.charAt(end)))end--;
            if(Character.toLowerCase(s.charAt(st))!= Character.toLowerCase(s.charAt(end)))return false;
            st++;end--;
        }
        return true;
    }

    //You're given an array height of length n, where height[i] represents the height of a vertical line at position i. Find two lines that, together with the x-axis, form a container that holds the most water. Return the maximum amount of water it can hold.
    //
    //Example:
    //Input: height = [1,8,6,2,5,4,8,3,7]
    //Output: 49
    //(Explanation: lines at index 1 (height 8) and index 8 (height 7) form a container of width 8-1=7 and height min(8,7)=7, area = 49.)
    static int maxAreaOfCon(int[] arr){
        int wid=0;
        int maxArea = Integer.MIN_VALUE;
        int st=0,end=arr.length -1;
        while(st<end){
            wid=end-st;
            int height = Math.min(arr[st],arr[end]);
            maxArea=Math.max(maxArea,wid*height);
            if(arr[st]<arr[end])st++;else end--; // taller valuew can store more water
        }
        return maxArea;
    }

    //Problem: Trapping Rain Water
    //
    //Given n non-negative integers representing an elevation map where the width of each bar is 1, compute how much water it can trap after raining.
    //
    //Example:
    //Input: height = [0,1,0,2,1,0,1,3,2,1,2,1]
    //Output: 6
    static int rainWater(int[] arr){
       int totalWater = 0;
       int leftMax=0,rightMax=0;
       int st=0,end=arr.length;
        for (int i = 0; i < arr.length; i++) {

        }
       return totalWater;
    }
    static void binarySearch(int[] arr,int target){

    }
}

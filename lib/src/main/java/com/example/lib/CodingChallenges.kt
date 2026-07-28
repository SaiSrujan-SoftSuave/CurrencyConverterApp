package com.example.lib

// =====================================================================
// ARRAYS
// =====================================================================

// --- Basic ---

/** Return the largest element in [arr]. */
//fun findMax(arr: IntArray): Int = arr.max()
fun findMax(arr: IntArray): Int {
    var max = 0
    for (i in arr) if(max < i) max = i
    return max
}

/** Return the smallest element in [arr]. */
fun findMin(arr: IntArray): Int = arr.min()

/** Return the sum of all elements in [arr]. */
fun sumArray(arr: IntArray): Int = arr.sum()

/** Return [arr] reversed. */
//fun reverseArray(arr: IntArray): IntArray = arr.reversedArray()
//fun reverseArray(arr: IntArray): IntArray {
//
//}

// --- Easy ---

/** Return the second largest distinct element in [arr]. */
fun findSecondLargest(arr: IntArray): Int {
    var max1 = Int.MIN_VALUE
    var max2= Int.MIN_VALUE
    for (ele in arr){
        if(ele > max1){
            max2=max1
            max1=ele
        }else if(ele > max2 && ele!=max1 ) max2=ele
    }
    return max2
}

/** Return [arr] with duplicate values removed, preserving order. */
fun removeDuplicates(arr: IntArray): IntArray {
    val set = LinkedHashSet<Int>()
    for(ele in arr)set.add(ele)
    return set.toIntArray()
}

/** Rotate [arr] to the right by [k] positions. */
fun rotateArrayByK(arr: IntArray, k: Int): IntArray = arr.copyOfRange(0,k).reversedArray()

/** Move all zeroes in [arr] to the end while keeping the relative order of non-zero elements. */
fun moveZerosToEnd(arr: IntArray): IntArray = TODO()

// --- Medium ---

/** Return the maximum sum of any contiguous subarray of [arr] (Kadane's algorithm). */
fun maxSubArraySum(arr: IntArray): Int = TODO()

/** [arr] contains n-1 distinct numbers from 1..n; return the missing number. */
fun findMissingNumber(arr: IntArray, n: Int): Int = TODO()

/** Return the indices of the two numbers in [arr] that add up to [target], or null if none. */
fun twoSum(arr: IntArray, target: Int): Pair<Int, Int>? = TODO()

/** Return an array where each element is the product of all elements in [arr] except itself, without division. */
fun productExceptSelf(arr: IntArray): IntArray = TODO()

/** Return the total units of water trapped between the bars described by heights [arr]. */
fun trappingRainWater(arr: IntArray): Int = TODO()

// =====================================================================
// 2D ARRAYS
// =====================================================================

// --- Basic ---

/** Return the sum of all elements in [matrix]. */
fun sum2DArray(matrix: Array<IntArray>): Int = TODO()

/** Return the transpose of [matrix]. */
fun transposeMatrix(matrix: Array<IntArray>): Array<IntArray> = TODO()

// --- Easy ---

/** Rotate a square [matrix] 90 degrees clockwise, in place. */
fun rotateMatrix90(matrix: Array<IntArray>): Array<IntArray> = TODO()

/** Return true if [target] exists anywhere in [matrix]. */
fun searchIn2DMatrix(matrix: Array<IntArray>, target: Int): Boolean = TODO()

// --- Medium ---

/** Return the elements of [matrix] in spiral order. */
fun spiralOrder(matrix: Array<IntArray>): List<Int> = TODO()

/** If an element in [matrix] is 0, set its entire row and column to 0, in place. */
fun setMatrixZeroes(matrix: Array<IntArray>): Array<IntArray> = TODO()

/** Return the number of islands (connected groups of 1s) in the binary grid [matrix]. */
fun numberOfIslands(matrix: Array<IntArray>): Int = TODO()

// =====================================================================
// STRINGS
// =====================================================================

// --- Basic ---

/** Return [str] reversed. */
fun reverseString(str: String): String = TODO()

/** Return true if [str] reads the same forwards and backwards. */
fun isPalindrome(str: String): Boolean = TODO()

// --- Easy ---

/** Return the count of vowels in [str]. */
fun countVowels(str: String): Int = TODO()

/** Return the first character in [str] that does not repeat, or null if none. */
fun firstNonRepeatingChar(str: String): Char? = TODO()

/** Return true if [str] contains only balanced/valid characters based on case (e.g. Caesar-style shift check). */
fun countCharacterFrequency(str: String): Map<Char, Int> = TODO()

// --- Medium ---

/** Return true if [a] and [b] are anagrams of each other. */
fun isAnagram(a: String, b: String): Boolean = TODO()

/** Return the length of the longest substring of [str] without repeating characters. */
fun longestSubstringWithoutRepeating(str: String): Int = TODO()

/** Group the words in [words] that are anagrams of each other. */
fun groupAnagrams(words: List<String>): List<List<String>> = TODO()

/** Return the minimum window substring of [str] that contains every character in [pattern]. */
fun minWindowSubstring(str: String, pattern: String): String = TODO()

// =====================================================================
// STACKS
// =====================================================================

// --- Basic ---

/** Push [value] onto [stack] and return the resulting stack. */
fun stackPush(stack: MutableList<Int>, value: Int): MutableList<Int> = TODO()

/** Pop and return the top value of [stack]. */
fun stackPop(stack: MutableList<Int>): Int = TODO()

// --- Easy ---

/** Return true if the brackets in [str] (e.g. "()[]{}") are validly matched and nested. */
fun isValidParentheses(str: String): Boolean = TODO()

/** Reverse the given [stack] using only stack operations (push/pop). */
fun reverseStack(stack: MutableList<Int>): MutableList<Int> = TODO()

// --- Medium ---

/** For each element in [arr], return the next element to its right that is greater, or -1 if none. */
fun nextGreaterElement(arr: IntArray): IntArray = TODO()

/** Evaluate the postfix (Reverse Polish) expression given in [tokens]. */
fun evaluatePostfixExpression(tokens: List<String>): Int = TODO()

/** A stack that supports push, pop, top, and retrieving the minimum element in O(1). */
class MinStack {
    fun push(value: Int): Unit = TODO()
    fun pop(): Int = TODO()
    fun top(): Int = TODO()
    fun getMin(): Int = TODO()
}

// =====================================================================
// QUEUES
// =====================================================================

// --- Basic ---

/** Enqueue [value] into [queue] and return the resulting queue. */
fun queueEnqueue(queue: MutableList<Int>, value: Int): MutableList<Int> = TODO()

/** Dequeue and return the front value of [queue]. */
fun queueDequeue(queue: MutableList<Int>): Int = TODO()

// --- Easy ---

/** Generate the binary representations of the numbers 1..n using a queue. */
fun generateBinaryNumbers(n: Int): List<String> = TODO()

// --- Medium ---

/** Return the maximum value in every sliding window of size [k] as it moves across [arr]. */
fun slidingWindowMaximum(arr: IntArray, k: Int): IntArray = TODO()

/** A queue implemented using only two stacks. */
class QueueUsingStacks {
    fun enqueue(value: Int): Unit = TODO()
    fun dequeue(): Int = TODO()
}

/** A stack implemented using only two queues. */
class StackUsingQueues {
    fun push(value: Int): Unit = TODO()
    fun pop(): Int = TODO()
}

// =====================================================================
// INTERVIEW FOCUSED
// =====================================================================

/** Merge all overlapping intervals in [intervals] and return the result sorted by start. */
fun mergeIntervals(intervals: List<Pair<Int, Int>>): List<Pair<Int, Int>> = TODO()

/** Return the element that appears more than n/2 times in [arr]. */
fun majorityElement(arr: IntArray): Int = TODO()

/** Return the first duplicate number found in [arr]. */
fun findDuplicateNumber(arr: IntArray): Int = TODO()

/** A fixed-capacity Least Recently Used cache. */
class LRUCache(capacity: Int) {
    fun get(key: Int): Int = TODO()
    fun put(key: Int, value: Int): Unit = TODO()
}

/** Return true if [str] can be segmented into a space-separated sequence of words from [wordDict]. */
fun wordBreak(str: String, wordDict: List<String>): Boolean = TODO()

/** Return the length of the longest increasing subsequence in [arr]. */
fun longestIncreasingSubsequence(arr: IntArray): Int = TODO()

/** Given [prices] on each day, return the maximum profit from buying and selling once. */
fun maxProfitFromStock(prices: IntArray): Int = TODO()

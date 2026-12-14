package net.mooctest;

import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Room / Hotel / Manager 的单元测试。
 *
 * 说明：所有打印到标准输出的方法均使用 ByteArrayOutputStream + System.setOut 捕获，
 * 并在 finally 中恢复 System.out。
 */
public class ExpTest {

    private static final String SEP = System.getProperty("line.separator");

    /** 被测动作，便于统一捕获 stdout / 异常。 */
    private interface Action {
        void run();
    }

    /** 一次动作执行的结果：捕获到的标准输出 + 抛出的运行时异常（没有则为 null）。 */
    private static final class Result {
        private final String output;
        private final RuntimeException error;

        private Result(String output, RuntimeException error) {
            this.output = output;
            this.error = error;
        }
    }

    @Before
    public void setUp() {
        // 重置 Hotel 中的静态房间列表
        new Hotel();
    }

    // ===================== 基础工具方法 =====================

    private Result run(Action action) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(buffer, true));
        RuntimeException error = null;
        try {
            action.run();
        } catch (RuntimeException e) {
            error = e;
        } finally {
            System.setOut(original);
        }
        return new Result(buffer.toString(), error);
    }

    private String outputOf(Action action) {
        Result result = run(action);
        if (result.error != null) {
            fail("Unexpected exception: " + result.error);
        }
        return result.output;
    }

    /** 断言动作抛出指定异常（消息完全匹配），并且失败时不会产生任何输出。 */
    private void assertFails(Action action, Class<? extends RuntimeException> type, String message) {
        Result result = run(action);
        assertNotNull("Expected " + type.getSimpleName() + " but nothing was thrown", result.error);
        assertTrue("Expected " + type.getName() + " but was " + result.error.getClass().getName(),
                type.isInstance(result.error));
        assertEquals(message, result.error.getMessage());
        assertEquals("Rejected operation should not print anything", "", result.output);
    }

    private static String successOutput(String operation, int roomCode) {
        return "Operation: " + operation + SEP
                + "Room: " + roomCode + SEP
                + "Result: Success" + SEP;
    }

    private static Room standardRoom(int roomCode) {
        return new Room(roomCode, RoomType.STANDARD, 1, 100.0);
    }

    private Room bookedRoom(int roomCode) {
        Room room = standardRoom(roomCode);
        run(room::book);
        return room;
    }

    private Room checkedInRoom(int roomCode) {
        Room room = standardRoom(roomCode);
        run(room::checkIn);
        return room;
    }

    private Room roomByCode(int roomCode) {
        for (Room room : Hotel.rooms) {
            if (room.getRoomCode() == roomCode) {
                return room;
            }
        }
        fail("Room not found: " + roomCode);
        return null;
    }

    // ===================== Room：构造与 getter =====================

    @Test
    public void testDefaultConstructor() {
        Room room = new Room();
        assertEquals(0, room.getRoomCode());
        assertNull(room.getType());
        assertEquals(0, room.getCapacity());
        assertEquals(0.0, room.getPrice(), 0.0);
        assertNotNull(room.getState());
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testGettersAndToString() {
        Room room = new Room(101, RoomType.ADVANCED, 3, 210.0);
        assertEquals(101, room.getRoomCode());
        assertEquals(RoomType.ADVANCED, room.getType());
        assertEquals(3, room.getCapacity());
        assertEquals(210.0, room.getPrice(), 1e-9);
        assertEquals("RoomState: Free", room.getState().toString());

        String expected = "RoomCode: 101" + SEP
                + "RoomType: Advanced Room" + SEP
                + "Capacity: 3" + SEP
                + "RoomState: Free" + SEP
                + "Price: 210.0" + SEP;
        assertEquals(expected, room.toString());
    }

    // ===================== Room：房间号边界 =====================

    @Test
    public void testRoomCodeAcceptedBoundaries() {
        // 101 是文档允许的下边界，999 是允许的上边界
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        assertEquals(101, room.getRoomCode());
        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());
        // 不含 "00" 的合法房号
        room.setRoomCode(909);
        assertEquals(909, room.getRoomCode());
    }

    @Test
    public void testRoomCodeRejectedOutOfRange() {
        // 100 不合法（实现为 roomCode <= 100 全部拒绝）
        assertFails(() -> new Room(100, RoomType.STANDARD, 1, 100.0),
                IllegalArgumentException.class, "Illegal RoomCode: 100");
        // 1000 不合法
        assertFails(() -> new Room(1000, RoomType.STANDARD, 1, 100.0),
                IllegalArgumentException.class, "Illegal RoomCode: 1000");
        // 小于 100 不合法
        assertFails(() -> new Room(99, RoomType.STANDARD, 1, 100.0),
                IllegalArgumentException.class, "Illegal RoomCode: 99");
        // setter 同样校验
        Room room = standardRoom(101);
        assertFails(() -> room.setRoomCode(1000),
                IllegalArgumentException.class, "Illegal RoomCode: 1000");
        assertEquals(101, room.getRoomCode());
    }

    @Test
    public void testRoomCodeContainingDoubleZeroRejected() {
        assertFails(() -> new Room(200, RoomType.STANDARD, 1, 100.0),
                IllegalArgumentException.class, "Illegal RoomCode: 200");
        assertFails(() -> new Room(900, RoomType.STANDARD, 1, 100.0),
                IllegalArgumentException.class, "Illegal RoomCode: 900");
        assertFails(() -> new Room(100, RoomType.STANDARD, 1, 100.0),
                IllegalArgumentException.class, "Illegal RoomCode: 100");

        Room room = standardRoom(101);
        assertFails(() -> room.setRoomCode(300),
                IllegalArgumentException.class, "Illegal RoomCode: 300");
        assertEquals(101, room.getRoomCode());
    }

    // ===================== Room：房间类型 =====================

    @Test
    public void testRoomTypeValidValues() {
        assertTrue(RoomType.isRoomType(RoomType.STANDARD));
        assertTrue(RoomType.isRoomType(RoomType.ADVANCED));
        assertTrue(RoomType.isRoomType(RoomType.DELUXE));

        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        assertEquals(RoomType.STANDARD, room.getType());
        room.setType(RoomType.DELUXE);
        assertEquals(RoomType.DELUXE, room.getType());
    }

    @Test
    public void testRoomTypeInvalidValues() {
        assertFalse(RoomType.isRoomType(null));
        assertFalse(RoomType.isRoomType(""));
        assertFalse(RoomType.isRoomType("standard room"));
        assertFalse(RoomType.isRoomType("Suite"));

        assertFails(() -> new Room(101, "Suite", 1, 100.0),
                IllegalArgumentException.class, "Type not exists: Suite");
        assertFails(() -> new Room(101, null, 1, 100.0),
                IllegalArgumentException.class, "Type not exists: null");

        Room room = standardRoom(101);
        assertFails(() -> room.setType("VIP"),
                IllegalArgumentException.class, "Type not exists: VIP");
        assertEquals(RoomType.STANDARD, room.getType());
    }

    // ===================== Room：容量边界 =====================

    @Test
    public void testCapacityAcceptedValues() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        assertEquals(1, room.getCapacity());
        room.setCapacity(4);
        assertEquals(4, room.getCapacity());
        // 5 与 10 在 Room 中是合法的（实现允许 1~10）
        room.setCapacity(5);
        assertEquals(5, room.getCapacity());
        room.setCapacity(10);
        assertEquals(10, room.getCapacity());
    }

    @Test
    public void testCapacityRejectedValues() {
        Room room = standardRoom(101);
        assertFails(() -> room.setCapacity(0),
                IllegalArgumentException.class, "Capacity should between 0~10.");
        assertFails(() -> room.setCapacity(11),
                IllegalArgumentException.class, "Capacity should between 0~10.");
        assertFails(() -> room.setCapacity(-1),
                IllegalArgumentException.class, "Capacity should between 0~10.");
        assertEquals(1, room.getCapacity());
        assertFails(() -> new Room(102, RoomType.STANDARD, 0, 100.0),
                IllegalArgumentException.class, "Capacity should between 0~10.");
    }

    // ===================== Room：价格边界 =====================

    @Test
    public void testPriceAcceptedValues() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        // 一位小数
        room.setPrice(100.5);
        assertEquals(100.5, room.getPrice(), 1e-9);
        // 两位小数
        room.setPrice(100.25);
        assertEquals(100.25, room.getPrice(), 1e-9);
        // 整数（toString 后只有一位小数）
        room.setPrice(99);
        assertEquals(99.0, room.getPrice(), 1e-9);
    }

    @Test
    public void testPriceRejectedValues() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        // 0 与负数被拒绝
        assertFails(() -> room.setPrice(0),
                IllegalArgumentException.class, "Price cannot less than zero: 0.0");
        assertFails(() -> room.setPrice(-1.5),
                IllegalArgumentException.class, "Price cannot less than zero: -1.5");
        assertEquals(100.0, room.getPrice(), 1e-9);
        // 三位小数被拒绝，且价格保持不变
        assertFails(() -> room.setPrice(100.125),
                IllegalArgumentException.class, "Price length is wrong: 100.125");
        assertEquals(100.0, room.getPrice(), 1e-9);
        assertFails(() -> new Room(102, RoomType.STANDARD, 1, 88.888),
                IllegalArgumentException.class, "Price length is wrong: 88.888");
    }

    // ===================== Room：三种状态 x 四个操作（12 种组合） =====================

    @Test
    public void testFreeStateBook() {
        Room room = standardRoom(101);
        String output = outputOf(room::book);
        assertEquals(successOutput("Book Room", 101), output);
        assertEquals("RoomState: Booked", room.getState().toString());
    }

    @Test
    public void testFreeStateUnsubscribeRejected() {
        Room room = standardRoom(101);
        assertFails(room::unsubscribe, IllegalStateException.class,
                "Cannot unsubscribe under current state, RoomState: Free");
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testFreeStateCheckIn() {
        Room room = standardRoom(101);
        String output = outputOf(room::checkIn);
        assertEquals(successOutput("Check In", 101), output);
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testFreeStateCheckOutRejected() {
        Room room = standardRoom(101);
        assertFails(room::checkOut, IllegalStateException.class,
                "Cannot check out under current state, RoomState: Free");
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testBookedStateBookRejected() {
        Room room = bookedRoom(101);
        assertEquals("RoomState: Booked", room.getState().toString());
        assertFails(room::book, IllegalStateException.class,
                "Cannot book under current state, RoomState: Booked");
        assertEquals("RoomState: Booked", room.getState().toString());
    }

    @Test
    public void testBookedStateUnsubscribe() {
        Room room = bookedRoom(101);
        String output = outputOf(room::unsubscribe);
        assertEquals(successOutput("Unsubscribe", 101), output);
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testBookedStateCheckIn() {
        Room room = bookedRoom(101);
        String output = outputOf(room::checkIn);
        assertEquals(successOutput("Check In", 101), output);
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testBookedStateCheckOutRejected() {
        Room room = bookedRoom(101);
        assertFails(room::checkOut, IllegalStateException.class,
                "Cannot check out under current state, RoomState: Booked");
        assertEquals("RoomState: Booked", room.getState().toString());
    }

    @Test
    public void testCheckInStateBookRejected() {
        Room room = checkedInRoom(101);
        assertEquals("RoomState: CheckIn", room.getState().toString());
        assertFails(room::book, IllegalStateException.class,
                "Cannot book under current state, RoomState: CheckIn");
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testCheckInStateUnsubscribeRejected() {
        Room room = checkedInRoom(101);
        assertFails(room::unsubscribe, IllegalStateException.class,
                "Cannot unsubscribe under current state, RoomState: CheckIn");
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testCheckInStateCheckInRejected() {
        Room room = checkedInRoom(101);
        assertFails(room::checkIn, IllegalStateException.class,
                "Cannot check in under current state, RoomState: CheckIn");
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testCheckInStateCheckOut() {
        Room room = checkedInRoom(101);
        String output = outputOf(room::checkOut);
        assertEquals(successOutput("Check Out", 101), output);
        assertEquals("RoomState: Free", room.getState().toString());
    }

    // ===================== Hotel：main / queryRoom =====================

    @Test
    public void testHotelMain() {
        String output = outputOf(() -> Hotel.main(new String[0]));
        assertEquals(Integer.MAX_VALUE + SEP, output);
    }

    @Test
    public void testQueryRoomFound() {
        Hotel.addRoom(RoomType.DELUXE, 101, 2);
        String output = outputOf(() -> Hotel.queryRoom(101));
        String expected = "RoomCode: 101" + SEP
                + "RoomType: Deluxe Room" + SEP
                + "Capacity: 2" + SEP
                + "RoomState: Free" + SEP
                + "Price: 240.0" + SEP;
        assertEquals(expected, output);
    }

    @Test
    public void testQueryRoomNotFound() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        assertFails(() -> Hotel.queryRoom(555), IllegalArgumentException.class, "Room not exist: 555");
    }

    // ===================== Hotel：addRoom =====================

    @Test
    public void testAddRoomPriceRule() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.ADVANCED, 102, 1);
        Hotel.addRoom(RoomType.DELUXE, 103, 1);
        Hotel.addRoom(RoomType.STANDARD, 104, 4);
        Hotel.addRoom(RoomType.ADVANCED, 105, 2);
        Hotel.addRoom(RoomType.DELUXE, 106, 3);

        assertEquals(6, Hotel.rooms.size());

        assertEquals(100.0, roomByCode(101).getPrice(), 1e-9);
        assertEquals(150.0, roomByCode(102).getPrice(), 1e-9);
        assertEquals(200.0, roomByCode(103).getPrice(), 1e-9);
        assertEquals(160.0, roomByCode(104).getPrice(), 1e-9);
        assertEquals(180.0, roomByCode(105).getPrice(), 1e-9);
        assertEquals(280.0, roomByCode(106).getPrice(), 1e-9);

        assertEquals(RoomType.DELUXE, roomByCode(103).getType());
        assertEquals(2, roomByCode(105).getCapacity());
        assertEquals("RoomState: Free", roomByCode(101).getState().toString());
    }

    @Test
    public void testAddRoomDuplicateRoomCode() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        assertFails(() -> Hotel.addRoom(RoomType.DELUXE, 101, 2),
                IllegalArgumentException.class, "Room Exist:101");
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void testAddRoomInvalidType() {
        assertFails(() -> Hotel.addRoom("Suite", 101, 2),
                IllegalArgumentException.class, "Type not exists: Suite");
        assertEquals(0, Hotel.rooms.size());
    }

    @Test
    public void testAddRoomInvalidCapacity() {
        assertFails(() -> Hotel.addRoom(RoomType.STANDARD, 101, 0),
                IllegalArgumentException.class, "Capacity should between 0~10.");
        assertEquals(0, Hotel.rooms.size());
    }

    /**
     * 文档要求 addRoom 的人数限定在 4 人以内，但实现并未校验容量上界，
     * 5 人依然会被成功添加，这里暴露该差异。
     */
    @Test
    public void testAddRoomCapacityAboveFourIsAccepted() {
        Hotel.addRoom(RoomType.STANDARD, 101, 5);
        assertEquals(1, Hotel.rooms.size());
        assertEquals(5, roomByCode(101).getCapacity());
        // 100 + (5-1)*20 = 180，标准房无加成
        assertEquals(180.0, roomByCode(101).getPrice(), 1e-9);
    }

    @Test
    public void testAddRoomInvalidRoomCode() {
        assertFails(() -> Hotel.addRoom(RoomType.STANDARD, 100, 1),
                IllegalArgumentException.class, "Illegal RoomCode: 100");
        assertFails(() -> Hotel.addRoom(RoomType.STANDARD, 1000, 1),
                IllegalArgumentException.class, "Illegal RoomCode: 1000");
        assertFails(() -> Hotel.addRoom(RoomType.STANDARD, 200, 1),
                IllegalArgumentException.class, "Illegal RoomCode: 200");
        assertEquals(0, Hotel.rooms.size());
    }

    // ===================== Hotel：removeRoomFromList =====================

    @Test
    public void testRemoveFreeRoomFromList() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.removeRoomFromList(101);
        assertEquals(0, Hotel.rooms.size());
    }

    @Test
    public void testRemoveRoomNotExist() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        assertFails(() -> Hotel.removeRoomFromList(102),
                IllegalArgumentException.class, "Room not Exist:102");
        assertEquals(1, Hotel.rooms.size());
    }

    /**
     * 文档要求“房间不是空闲状态应抛出异常”，但实现未校验状态，
     * 预定中的房间会被直接删除，这里暴露该差异。
     */
    @Test
    public void testRemoveNonFreeRoomDoesNotThrow() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        run(() -> roomByCode(101).book());
        assertEquals("RoomState: Booked", roomByCode(101).getState().toString());

        Hotel.removeRoomFromList(101);
        assertEquals(0, Hotel.rooms.size());
    }

    // ===================== Hotel：printAllRoomsInfo =====================

    @Test
    public void testPrintAllRoomsInfoOrder() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);   // Free, 100.0
        Hotel.addRoom(RoomType.DELUXE, 102, 2);     // Free, 240.0
        Hotel.addRoom(RoomType.ADVANCED, 103, 3);   // Free, 210.0

        String expected = roomByCode(102).toString()
                + roomByCode(103).toString()
                + roomByCode(101).toString();

        String output = outputOf(Hotel::printAllRoomsInfo);
        assertEquals(expected, output);
    }

    @Test
    public void testPrintAllRoomsInfoSameTypeAndPriceOrderByRoomCodeDesc() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.STANDARD, 102, 1);

        String expected = roomByCode(102).toString() + roomByCode(101).toString();
        assertEquals(expected, outputOf(Hotel::printAllRoomsInfo));
    }

    /**
     * 文档顺序为 空闲 -> 预定 -> 入住，但实现使用权重 空闲(3) > 入住(2) > 预定(1) 降序，
     * 实际输出顺序是 空闲 -> 入住 -> 预定，这里暴露该差异。
     */
    @Test
    public void testPrintAllRoomsInfoStateOrder() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.STANDARD, 102, 1);
        Hotel.addRoom(RoomType.STANDARD, 103, 1);

        Room free = roomByCode(101);
        Room booked = roomByCode(102);
        Room checkedIn = roomByCode(103);
        run(booked::book);
        run(checkedIn::checkIn);

        String expected = free.toString() + checkedIn.toString() + booked.toString();
        assertEquals(expected, outputOf(Hotel::printAllRoomsInfo));
    }

    // ===================== Hotel：getFreeRooms =====================

    @Test
    public void testGetFreeRooms() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);   // Free, 100.0
        Hotel.addRoom(RoomType.ADVANCED, 102, 1);   // Free, 150.0
        Hotel.addRoom(RoomType.DELUXE, 103, 1);     // Free, 200.0
        Hotel.addRoom(RoomType.STANDARD, 104, 1);   // 将被预定，不应出现在结果中
        run(() -> roomByCode(104).book());

        List<Room> freeRooms = null;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(buffer, true));
        try {
            freeRooms = Hotel.getFreeRooms();
        } finally {
            System.setOut(original);
        }

        assertNotNull(freeRooms);
        assertEquals(3, freeRooms.size());
        // 豪华房 -> 高级房 -> 标准房
        assertEquals(103, freeRooms.get(0).getRoomCode());
        assertEquals(102, freeRooms.get(1).getRoomCode());
        assertEquals(101, freeRooms.get(2).getRoomCode());
        for (Room room : freeRooms) {
            assertEquals("RoomState: Free", room.getState().toString());
        }
        // 文档声称会打印返回的房间列表，实现实际没有任何输出
        assertEquals("", buffer.toString());
    }

    @Test
    public void testGetFreeRoomsEmpty() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        run(() -> roomByCode(101).book());
        List<Room> freeRooms = Hotel.getFreeRooms();
        assertNotNull(freeRooms);
        assertTrue(freeRooms.isEmpty());
    }

    // ===================== Manager：checkIn =====================

    @Test
    public void testCheckInOneAndThreeDaysNoDiscount() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);   // 100.0
        Hotel.addRoom(RoomType.STANDARD, 102, 1);   // 100.0
        Manager manager = new Manager();

        final double[] costs = new double[2];

        String output1 = outputOf(() -> costs[0] = manager.checkIn(1, 101));
        assertEquals(successOutput("Check In", 101), output1);
        assertEquals(100.0, costs[0], 1e-6);
        assertEquals("RoomState: CheckIn", roomByCode(101).getState().toString());

        String output3 = outputOf(() -> costs[1] = manager.checkIn(3, 102));
        assertEquals(successOutput("Check In", 102), output3);
        assertEquals(300.0, costs[1], 1e-6);
        assertEquals("RoomState: CheckIn", roomByCode(102).getState().toString());
    }

    @Test
    public void testCheckInFourAndSevenDaysTenPercentDiscount() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);   // 100.0
        Hotel.addRoom(RoomType.STANDARD, 102, 1);   // 100.0
        Manager manager = new Manager();

        final double[] costs = new double[2];

        outputOf(() -> costs[0] = manager.checkIn(4, 101));
        assertEquals(360.0, costs[0], 1e-6);

        outputOf(() -> costs[1] = manager.checkIn(7, 102));
        assertEquals(630.0, costs[1], 1e-6);
    }

    @Test
    public void testCheckInEightDaysTwentyPercentDiscount() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);   // 100.0
        Manager manager = new Manager();

        final double[] cost = new double[1];
        String output = outputOf(() -> cost[0] = manager.checkIn(8, 101));

        assertEquals(successOutput("Check In", 101), output);
        assertEquals(640.0, cost[0], 1e-6);
        assertEquals("RoomState: CheckIn", roomByCode(101).getState().toString());
    }

    /**
     * 天数校验发生在办理入住之后：异常抛出时房间已经是 CheckIn 状态，
     * 并且已经打印了入住成功信息。
     */
    @Test
    public void testCheckInZeroDaysRejected() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Manager manager = new Manager();

        Result result = run(() -> manager.checkIn(0, 101));

        assertNotNull(result.error);
        assertTrue(result.error instanceof IllegalArgumentException);
        assertEquals("Days should larger than zero.", result.error.getMessage());
        assertEquals(successOutput("Check In", 101), result.output);
        assertEquals("RoomState: CheckIn", roomByCode(101).getState().toString());
    }

    @Test
    public void testCheckInNegativeDaysRejected() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Manager manager = new Manager();

        Result result = run(() -> manager.checkIn(-1, 101));

        assertNotNull(result.error);
        assertTrue(result.error instanceof IllegalArgumentException);
        assertEquals("Days should larger than zero.", result.error.getMessage());
        assertEquals(successOutput("Check In", 101), result.output);
    }

    @Test
    public void testCheckInRoomNotExist() {
        Manager manager = new Manager();
        assertFails(() -> manager.checkIn(1, 999), NullPointerException.class, "Room not exists: 999");
    }

    @Test
    public void testCheckInTwiceRejected() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Manager manager = new Manager();
        outputOf(() -> manager.checkIn(1, 101));

        assertFails(() -> manager.checkIn(2, 101), IllegalStateException.class,
                "Cannot check in under current state, RoomState: CheckIn");
    }

    // ===================== Manager：transferPrice =====================

    @Test
    public void testTransferPriceBasics() {
        Manager manager = new Manager();
        assertEquals("", manager.transferPrice(0));
        assertEquals("I", manager.transferPrice(1));
        assertEquals("IV", manager.transferPrice(4));
        assertEquals("IX", manager.transferPrice(9));
        assertEquals("LVIII", manager.transferPrice(58));
        assertEquals("MCMXCIV", manager.transferPrice(1994));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999));
    }

    @Test
    public void testTransferPriceRounding() {
        Manager manager = new Manager();
        assertEquals("XL", manager.transferPrice(40.4));
        assertEquals("XLI", manager.transferPrice(40.6));
        assertEquals("C", manager.transferPrice(100.4));
        assertEquals("CI", manager.transferPrice(100.6));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999.4));
    }

    @Test
    public void testTransferPriceOutOfRange() {
        Manager manager = new Manager();
        assertNull(manager.transferPrice(-1));
        assertNull(manager.transferPrice(4000));
        // 四舍五入后为 4000，超出 1~3999 范围
        assertNull(manager.transferPrice(3999.6));
    }
}

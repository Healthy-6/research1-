package net.mooctest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

public class ExpTest {

    private static final String SEP = System.getProperty("line.separator");
    private static final double DELTA = 1e-6;

    @Before
    public void setUp() {
        // 每个测试方法前重置静态房间列表
        new Hotel();
    }

    // ==================== 工具方法 ====================

    private static <T extends Throwable> T assertThrowsEx(Class<T> expected, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            assertTrue("Expected " + expected.getName() + " but was " + t.getClass().getName(),
                    expected.isInstance(t));
            return expected.cast(t);
        }
        fail("Expected " + expected.getName() + " but nothing was thrown");
        return null;
    }

    /** 捕获标准输出，finally 中恢复 System.out */
    private static String capture(Runnable action) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(bos));
        try {
            action.run();
            System.setOut(original);
            return bos.toString();
        } finally {
            System.setOut(original);
        }
    }

    private static Room find(int roomCode) {
        for (Room r : Hotel.rooms) {
            if (r.getRoomCode() == roomCode) {
                return r;
            }
        }
        return null;
    }

    private static Room booked(int code) {
        Room room = new Room(code, "Standard Room", 2, 100);
        capture(room::book);
        return room;
    }

    private static Room checkedIn(int code) {
        Room room = new Room(code, "Standard Room", 2, 100);
        capture(room::checkIn);
        return room;
    }

    private static String bookOutput(int code) {
        return "Operation: Book Room" + SEP + "Room: " + code + SEP + "Result: Success" + SEP;
    }

    private static String unsubscribeOutput(int code) {
        return "Operation: Unsubscribe" + SEP + "Room: " + code + SEP + "Result: Success" + SEP;
    }

    private static String checkInOutput(int code) {
        return "Operation: Check In" + SEP + "Room: " + code + SEP + "Result: Success" + SEP;
    }

    private static String checkOutOutput(int code) {
        return "Operation: Check Out" + SEP + "Room: " + code + SEP + "Result: Success" + SEP;
    }

    /** 调用 Manager.checkIn 并断言其打印内容 */
    private double checkInCaptured(Manager manager, int days, int roomCode) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(bos));
        double result;
        try {
            result = manager.checkIn(days, roomCode);
            System.setOut(original);
        } finally {
            System.setOut(original);
        }
        assertEquals(checkInOutput(roomCode), bos.toString());
        return result;
    }

    // ==================== Room：构造与 getter ====================

    @Test
    public void testRoomDefaultConstructor() {
        Room room = new Room();
        assertEquals("RoomState: Free", room.getState().toString());
        assertEquals(0, room.getRoomCode());
        assertEquals(0, room.getCapacity());
        assertEquals(0.0, room.getPrice(), DELTA);
        assertNull(room.getType());
        assertEquals("RoomCode: 0" + SEP
                + "RoomType: null" + SEP
                + "Capacity: 0" + SEP
                + "RoomState: Free" + SEP
                + "Price: 0.0" + SEP, room.toString());
    }

    @Test
    public void testRoomToString() {
        Room room = new Room(123, "Deluxe Room", 3, 199.5);
        assertEquals("RoomCode: 123" + SEP
                + "RoomType: Deluxe Room" + SEP
                + "Capacity: 3" + SEP
                + "RoomState: Free" + SEP
                + "Price: 199.5" + SEP, room.toString());
    }

    // ==================== Room：房号边界 ====================

    @Test
    public void testRoomCodeBoundary() {
        Room room = new Room();

        // 合法：101 ~ 999 且不包含 "00"
        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());
        room.setRoomCode(110);
        assertEquals(110, room.getRoomCode());
        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());

        // 100 非法（<=100）
        assertThrowsEx(IllegalArgumentException.class, () -> room.setRoomCode(100));
        // 1000 非法（>999）
        assertThrowsEx(IllegalArgumentException.class, () -> room.setRoomCode(1000));
        // 包含 "00" 非法
        assertThrowsEx(IllegalArgumentException.class, () -> room.setRoomCode(200));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setRoomCode(300));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setRoomCode(1001));
        // 其他非法输入
        assertThrowsEx(IllegalArgumentException.class, () -> room.setRoomCode(99));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setRoomCode(0));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setRoomCode(-101));

        // 失败的设置不应覆盖原值
        assertEquals(999, room.getRoomCode());
    }

    @Test
    public void testRoomCodeViaConstructor() {
        assertThrowsEx(IllegalArgumentException.class, () -> new Room(100, "Standard Room", 1, 100));
        assertThrowsEx(IllegalArgumentException.class, () -> new Room(1000, "Standard Room", 1, 100));
        assertThrowsEx(IllegalArgumentException.class, () -> new Room(400, "Standard Room", 1, 100));
        assertEquals(101, new Room(101, "Standard Room", 1, 100).getRoomCode());
    }

    // ==================== Room：容量边界 ====================

    @Test
    public void testCapacityBoundary() {
        Room room = new Room(101, "Standard Room", 1, 100);
        assertEquals(1, room.getCapacity());
        room.setCapacity(4);
        assertEquals(4, room.getCapacity());
        room.setCapacity(5);
        assertEquals(5, room.getCapacity());
        room.setCapacity(10);
        assertEquals(10, room.getCapacity());

        assertThrowsEx(IllegalArgumentException.class, () -> room.setCapacity(0));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setCapacity(11));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setCapacity(-1));

        assertEquals(10, room.getCapacity());
    }

    // ==================== Room：价格边界 ====================

    @Test
    public void testPriceBoundary() {
        Room room = new Room(101, "Standard Room", 1, 100.5);
        // 一位小数合法
        assertEquals(100.5, room.getPrice(), DELTA);

        // 两位小数合法
        room.setPrice(199.99);
        assertEquals(199.99, room.getPrice(), DELTA);

        // 整数价格合法
        room.setPrice(120);
        assertEquals(120.0, room.getPrice(), DELTA);

        // 0 与负数非法
        assertThrowsEx(IllegalArgumentException.class, () -> room.setPrice(0));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setPrice(-1));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setPrice(-0.5));

        // 三位小数非法
        assertThrowsEx(IllegalArgumentException.class, () -> room.setPrice(100.123));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setPrice(0.001));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setPrice(199.999));

        assertEquals(120.0, room.getPrice(), DELTA);
    }

    // ==================== Room：类型校验 ====================

    @Test
    public void testTypeValidation() {
        Room room = new Room();
        room.setType(RoomType.STANDARD);
        assertEquals("Standard Room", room.getType());
        room.setType(RoomType.ADVANCED);
        assertEquals("Advanced Room", room.getType());
        room.setType(RoomType.DELUXE);
        assertEquals("Deluxe Room", room.getType());

        assertThrowsEx(IllegalArgumentException.class, () -> room.setType("Family Room"));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setType("standard room"));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setType(""));
        assertThrowsEx(IllegalArgumentException.class, () -> room.setType(null));

        assertEquals("Deluxe Room", room.getType());
    }

    @Test
    public void testRoomTypeIsRoomType() {
        assertTrue(RoomType.isRoomType("Standard Room"));
        assertTrue(RoomType.isRoomType("Advanced Room"));
        assertTrue(RoomType.isRoomType("Deluxe Room"));
        assertTrue(!RoomType.isRoomType("Family Room"));
        assertTrue(!RoomType.isRoomType(null));
    }

    // ==================== 状态机：FreeTimeState 的 4 种操作 ====================

    @Test
    public void testFreeBook() {
        Room room = new Room(101, "Standard Room", 2, 100);
        assertEquals("RoomState: Free", room.getState().toString());
        assertEquals(bookOutput(101), capture(room::book));
        assertEquals("RoomState: Booked", room.getState().toString());
    }

    @Test
    public void testFreeUnsubscribeRejected() {
        Room room = new Room(101, "Standard Room", 2, 100);
        IllegalStateException e = assertThrowsEx(IllegalStateException.class, room::unsubscribe);
        assertEquals("Cannot unsubscribe under current state, RoomState: Free", e.getMessage());
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testFreeCheckIn() {
        Room room = new Room(101, "Standard Room", 2, 100);
        assertEquals(checkInOutput(101), capture(room::checkIn));
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testFreeCheckOutRejected() {
        Room room = new Room(101, "Standard Room", 2, 100);
        IllegalStateException e = assertThrowsEx(IllegalStateException.class, room::checkOut);
        assertEquals("Cannot check out under current state, RoomState: Free", e.getMessage());
        assertEquals("RoomState: Free", room.getState().toString());
    }

    // ==================== 状态机：BookedState 的 4 种操作 ====================

    @Test
    public void testBookedBookRejected() {
        Room room = booked(101);
        IllegalStateException e = assertThrowsEx(IllegalStateException.class, room::book);
        assertEquals("Cannot book under current state, RoomState: Booked", e.getMessage());
        assertEquals("RoomState: Booked", room.getState().toString());
    }

    @Test
    public void testBookedUnsubscribe() {
        Room room = booked(101);
        assertEquals(unsubscribeOutput(101), capture(room::unsubscribe));
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testBookedCheckIn() {
        Room room = booked(101);
        assertEquals(checkInOutput(101), capture(room::checkIn));
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testBookedCheckOutRejected() {
        Room room = booked(101);
        IllegalStateException e = assertThrowsEx(IllegalStateException.class, room::checkOut);
        assertEquals("Cannot check out under current state, RoomState: Booked", e.getMessage());
        assertEquals("RoomState: Booked", room.getState().toString());
    }

    // ==================== 状态机：CheckInState 的 4 种操作 ====================

    @Test
    public void testCheckInBookRejected() {
        Room room = checkedIn(101);
        IllegalStateException e = assertThrowsEx(IllegalStateException.class, room::book);
        assertEquals("Cannot book under current state, RoomState: CheckIn", e.getMessage());
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testCheckInUnsubscribeRejected() {
        Room room = checkedIn(101);
        IllegalStateException e = assertThrowsEx(IllegalStateException.class, room::unsubscribe);
        assertEquals("Cannot unsubscribe under current state, RoomState: CheckIn", e.getMessage());
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testCheckInCheckInRejected() {
        Room room = checkedIn(101);
        IllegalStateException e = assertThrowsEx(IllegalStateException.class, room::checkIn);
        assertEquals("Cannot check in under current state, RoomState: CheckIn", e.getMessage());
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testCheckInCheckOut() {
        Room room = checkedIn(101);
        assertEquals(checkOutOutput(101), capture(room::checkOut));
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testFullLifeCycle() {
        Room room = new Room(101, "Standard Room", 2, 100);
        assertEquals(bookOutput(101), capture(room::book));
        assertEquals(unsubscribeOutput(101), capture(room::unsubscribe));
        assertEquals(bookOutput(101), capture(room::book));
        assertEquals(checkInOutput(101), capture(room::checkIn));
        assertEquals(checkOutOutput(101), capture(room::checkOut));
        assertEquals("RoomState: Free", room.getState().toString());
    }

    // ==================== Hotel：初始化 ====================

    @Test
    public void testHotelInitResetsRooms() {
        Hotel.addRoom("Standard Room", 101, 1);
        assertEquals(1, Hotel.rooms.size());
        new Hotel();
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testHotelMain() {
        assertEquals(Integer.MAX_VALUE + SEP, capture(() -> Hotel.main(new String[0])));
    }

    // ==================== Hotel：queryRoom ====================

    @Test
    public void testQueryRoom() {
        Hotel.addRoom("Deluxe Room", 201, 2); // (100 + 20) * 2 = 240
        Room room = find(201);
        assertEquals(room.toString(), capture(() -> Hotel.queryRoom(201)));

        IllegalArgumentException e = assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.queryRoom(202));
        assertEquals("Room not exist: 202", e.getMessage());
    }

    @Test
    public void testQueryRoomOnEmptyHotel() {
        IllegalArgumentException e = assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.queryRoom(101));
        assertEquals("Room not exist: 101", e.getMessage());
    }

    // ==================== Hotel：addRoom ====================

    @Test
    public void testAddRoomFieldsAndPrice() {
        Hotel.addRoom("Standard Room", 101, 1);
        Room r101 = find(101);
        assertEquals(101, r101.getRoomCode());
        assertEquals("Standard Room", r101.getType());
        assertEquals(1, r101.getCapacity());
        assertEquals(100.0, r101.getPrice(), DELTA);
        assertEquals("RoomState: Free", r101.getState().toString());

        Hotel.addRoom("Standard Room", 102, 4);   // 100 + 3 * 20 = 160
        assertEquals(160.0, find(102).getPrice(), DELTA);

        Hotel.addRoom("Advanced Room", 103, 2);   // (100 + 20) * 1.5 = 180
        assertEquals(180.0, find(103).getPrice(), DELTA);

        Hotel.addRoom("Deluxe Room", 104, 3);     // (100 + 40) * 2 = 280
        assertEquals(280.0, find(104).getPrice(), DELTA);

        Hotel.addRoom("Deluxe Room", 105, 4);     // (100 + 60) * 2 = 320
        assertEquals(320.0, find(105).getPrice(), DELTA);

        assertEquals(5, Hotel.rooms.size());
    }

    @Test
    public void testAddRoomIllegalArguments() {
        Hotel.addRoom("Standard Room", 101, 1);

        // 房号重复
        IllegalArgumentException e = assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.addRoom("Standard Room", 101, 2));
        assertEquals("Room Exist:101", e.getMessage());

        // 房间类型非法
        e = assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.addRoom("Family Room", 102, 1));
        assertEquals("Type not exists: Family Room", e.getMessage());

        // 容量非法（0 / 11 / 负数）
        assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.addRoom("Standard Room", 102, 0));
        assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.addRoom("Standard Room", 102, 11));
        assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.addRoom("Standard Room", 102, -3));

        // 房号非法
        assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.addRoom("Standard Room", 100, 1));
        assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.addRoom("Standard Room", 200, 1));
        assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.addRoom("Standard Room", 1000, 1));

        // 失败的新增不应改变列表
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void testAddRoomCapacityAboveFour() {
        // 文档说“人数限定在4个人以内（包括4人）”，但实现只受 Room.setCapacity(1~10) 限制，
        // 5~10 人也会被接受，此处断言以暴露实现与文档的差异
        Hotel.addRoom("Standard Room", 101, 5);
        assertEquals(5, find(101).getCapacity());
        assertEquals(180.0, find(101).getPrice(), DELTA);  // 100 + 4 * 20

        Hotel.addRoom("Deluxe Room", 102, 10);
        assertEquals(10, find(102).getCapacity());
        assertEquals(560.0, find(102).getPrice(), DELTA);  // (100 + 9 * 20) * 2

        assertEquals(2, Hotel.rooms.size());
    }

    // ==================== Hotel：removeRoomFromList ====================

    @Test
    public void testRemoveRoomFromList() {
        Hotel.addRoom("Standard Room", 101, 1);
        assertEquals(1, Hotel.rooms.size());
        Hotel.removeRoomFromList(101);
        assertEquals(0, Hotel.rooms.size());

        IllegalArgumentException e = assertThrowsEx(IllegalArgumentException.class,
                () -> Hotel.removeRoomFromList(101));
        assertEquals("Room not Exist:101", e.getMessage());
    }

    @Test
    public void testRemoveNonFreeRoom() {
        Hotel.addRoom("Standard Room", 101, 1);
        capture(find(101)::book);
        assertEquals("RoomState: Booked", find(101).getState().toString());

        // 文档要求“房间不是空闲状态则抛出异常”，但实现未校验状态直接删除，
        // 此处断言暴露该差异
        Hotel.removeRoomFromList(101);
        assertTrue(Hotel.rooms.isEmpty());
    }

    // ==================== Hotel：printAllRoomsInfo ====================

    @Test
    public void testPrintAllRoomsInfoEmpty() {
        assertTrue(Hotel.rooms.isEmpty());
        assertEquals("", capture(Hotel::printAllRoomsInfo));
    }

    @Test
    public void testPrintAllRoomsInfoSorting() {
        Hotel.addRoom("Standard Room", 101, 1);  // 100 Free
        Hotel.addRoom("Advanced Room", 102, 1);  // 150 Free
        Hotel.addRoom("Deluxe Room", 103, 1);    // 200 Free
        Hotel.addRoom("Standard Room", 104, 2);  // 120 -> Booked
        Hotel.addRoom("Standard Room", 105, 1);  // 100 -> CheckIn
        Hotel.addRoom("Standard Room", 106, 1);  // 100 Free

        capture(find(104)::book);
        capture(find(105)::checkIn);

        String out = capture(Hotel::printAllRoomsInfo);

        // 实现按 getValue 数值降序排序的结果
        String expected = find(102).toString()   // Fre + Advanced
                + find(103).toString()           // Free + Deluxe
                + find(106).toString()           // Free + Standard + 价格相同，房号大者在前
                + find(101).toString()           // Free + Standard
                + find(105).toString()           // CheckIn
                + find(104).toString();          // Booked
        assertEquals(expected, out);

        // 暴露差异：文档要求状态顺序 空闲 -> 预定 -> 入住，
        // 实现却把入住(CheckIn)排在了预定(Booked)之前
        assertTrue("Implementation sorts CheckIn before Booked, doc says Booked before CheckIn",
                out.indexOf(find(105).toString()) < out.indexOf(find(104).toString()));

        // 暴露差异：文档要求类型顺序 豪华 -> 高级 -> 标准，
        // 实现却把高级房排在了豪华房之前
        assertTrue("Implementation sorts Advanced before Deluxe, doc says Deluxe before Advanced",
                out.indexOf(find(102).toString()) < out.indexOf(find(103).toString()));
    }

    // ==================== Hotel：getFreeRooms ====================

    @Test
    public void testGetFreeRoomsEmpty() {
        assertTrue(Hotel.getFreeRooms().isEmpty());
        // 文档说“打印返回的RoomList”，实现并没有打印
        assertEquals("", capture(() -> Hotel.getFreeRooms()));
    }

    @Test
    public void testGetFreeRooms() {
        Hotel.addRoom("Standard Room", 101, 1);  // 100
        Hotel.addRoom("Standard Room", 102, 2);  // 120
        Hotel.addRoom("Advanced Room", 103, 1);  // 150
        Hotel.addRoom("Deluxe Room", 104, 1);    // 200
        Hotel.addRoom("Standard Room", 105, 1);  // 100
        Hotel.addRoom("Standard Room", 106, 1);  // 100 -> Booked 不返回
        capture(find(106)::book);

        List<Room> free = Hotel.getFreeRooms();
        assertEquals(5, free.size());

        // 类型：豪华 -> 高级 -> 标准；同类型价格高者在前；同价格房号大者在前
        assertEquals(104, free.get(0).getRoomCode());
        assertEquals(103, free.get(1).getRoomCode());
        assertEquals(102, free.get(2).getRoomCode());
        assertEquals(105, free.get(3).getRoomCode());
        assertEquals(101, free.get(4).getRoomCode());

        for (Room r : free) {
            assertEquals("RoomState: Free", r.getState().toString());
        }
    }

    // ==================== Manager：checkIn 天数折扣 ====================

    @Test
    public void testManagerCheckInDiscount() {
        Hotel.addRoom("Standard Room", 101, 1);  // 100
        Hotel.addRoom("Standard Room", 102, 1);
        Hotel.addRoom("Standard Room", 103, 1);
        Hotel.addRoom("Standard Room", 104, 1);
        Hotel.addRoom("Standard Room", 105, 1);
        Hotel.addRoom("Standard Room", 106, 1);

        Manager manager = new Manager();

        assertEquals(100.0, checkInCaptured(manager, 1, 101), DELTA);  // 1 天无折扣
        assertEquals("RoomState: CheckIn", find(101).getState().toString());

        assertEquals(300.0, checkInCaptured(manager, 3, 102), DELTA);  // 3 天无折扣
        assertEquals(360.0, checkInCaptured(manager, 4, 103), DELTA);  // 4 天 9 折
        assertEquals(630.0, checkInCaptured(manager, 7, 104), DELTA);  // 7 天 9 折
        assertEquals(640.0, checkInCaptured(manager, 8, 105), DELTA);  // 8 天 8 折

        assertEquals("RoomState: CheckIn", find(105).getState().toString());
        assertEquals("RoomState: Free", find(106).getState().toString());
    }

    @Test
    public void testManagerCheckInZeroDays() {
        Hotel.addRoom("Standard Room", 101, 1);
        Manager manager = new Manager();

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(bos));
        IllegalArgumentException e;
        try {
            e = assertThrowsEx(IllegalArgumentException.class, () -> manager.checkIn(0, 101));
            System.setOut(original);
        } finally {
            System.setOut(original);
        }

        assertEquals("Days should larger than zero.", e.getMessage());
        // 抛异常前已经执行了 room.checkIn()，房间状态被错误地改成入住
        assertEquals(checkInOutput(101), bos.toString());
        assertEquals("RoomState: CheckIn", find(101).getState().toString());
    }

    @Test
    public void testManagerCheckInNegativeDays() {
        Hotel.addRoom("Standard Room", 101, 1);
        Manager manager = new Manager();
        IllegalArgumentException e = assertThrowsEx(IllegalArgumentException.class,
                () -> manager.checkIn(-1, 101));
        assertEquals("Days should larger than zero.", e.getMessage());
    }

    @Test
    public void testManagerCheckInRoomNotExist() {
        Manager manager = new Manager();
        NullPointerException e = assertThrowsEx(NullPointerException.class,
                () -> manager.checkIn(1, 101));
        assertEquals("Room not exists: 101", e.getMessage());
    }

    @Test
    public void testManagerCheckInBookedRoom() {
        Hotel.addRoom("Standard Room", 101, 1); // 100
        capture(find(101)::book);
        Manager manager = new Manager();
        assertEquals(200.0, checkInCaptured(manager, 2, 101), DELTA);
        assertEquals("RoomState: CheckIn", find(101).getState().toString());
    }

    @Test
    public void testManagerCheckInNonFreeRoom() {
        Hotel.addRoom("Standard Room", 101, 1);
        capture(find(101)::checkIn);
        Manager manager = new Manager();

        IllegalStateException e = assertThrowsEx(IllegalStateException.class,
                () -> manager.checkIn(2, 101));
        assertEquals("Cannot check in under current state, RoomState: CheckIn", e.getMessage());
    }

    @Test
    public void testManagerCheckInWithDiscountPrice() {
        Hotel.addRoom("Deluxe Room", 101, 2); // (100 + 20) * 2 = 240
        Manager manager = new Manager();
        assertEquals(960.0, checkInCaptured(manager, 5, 101), DELTA); // 240 * 5 * 0.9
    }

    // ==================== Manager：transferPrice ====================

    @Test
    public void testTransferPriceRoman() {
        Manager manager = new Manager();

        assertEquals("I", manager.transferPrice(1));
        assertEquals("III", manager.transferPrice(3));
        assertEquals("IV", manager.transferPrice(4));
        assertEquals("V", manager.transferPrice(5));
        assertEquals("IX", manager.transferPrice(9));
        assertEquals("X", manager.transferPrice(10));
        assertEquals("XL", manager.transferPrice(40));
        assertEquals("L", manager.transferPrice(50));
        assertEquals("XC", manager.transferPrice(90));
        assertEquals("C", manager.transferPrice(100));
        assertEquals("CD", manager.transferPrice(400));
        assertEquals("D", manager.transferPrice(500));
        assertEquals("CM", manager.transferPrice(900));
        assertEquals("M", manager.transferPrice(1000));
        assertEquals("MCMXCIV", manager.transferPrice(1994));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999));
    }

    @Test
    public void testTransferPriceRounding() {
        Manager manager = new Manager();
        assertEquals("I", manager.transferPrice(1.4));   // 四舍五入为 1
        assertEquals("II", manager.transferPrice(1.5));  // 四舍五入为 2
        assertEquals("II", manager.transferPrice(2.49)); // 四舍五入为 2
        assertEquals("IV", manager.transferPrice(3.6));  // 四舍五入为 4
        assertEquals("CI", manager.transferPrice(100.6));
        assertEquals("M", manager.transferPrice(999.5));
    }

    @Test
    public void testTransferPriceOutOfRange() {
        Manager manager = new Manager();
        assertNull(manager.transferPrice(4000));
        assertNull(manager.transferPrice(4000.6));
        assertNull(manager.transferPrice(-1));
        assertNull(manager.transferPrice(-0.6));
        // 四舍五入后为 0，实现返回空串而不是 null
        assertEquals("", manager.transferPrice(0));
        assertEquals("", manager.transferPrice(0.4));
    }
}

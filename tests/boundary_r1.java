package net.mooctest;

import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ExpTest {

    private static final String SEP = System.getProperty("line.separator");

    @Before
    public void setUp() {
        new Hotel();
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private interface Action {
        void run();
    }

    private static Throwable expectThrow(Class<? extends Throwable> expected, Action action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (!expected.isInstance(t)) {
                throw new AssertionError("Expected " + expected.getName() + " but was "
                        + t.getClass().getName() + ": " + t.getMessage(), t);
            }
            return t;
        }
        throw new AssertionError("Expected " + expected.getName() + " but nothing was thrown");
    }

    private static String captureOutput(Action action) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(baos));
            action.run();
        } finally {
            System.setOut(original);
        }
        return baos.toString();
    }

    private static Room addRoom(int code, String type, int capacity, double price) {
        Room room = new Room(code, type, capacity, price);
        Hotel.rooms.add(room);
        return room;
    }

    private static Room roomInState(String state) {
        Room room = new Room(101, RoomType.STANDARD, 2, 100.0);
        if ("Booked".equals(state)) {
            room.setState(new BookedState());
        } else if ("CheckIn".equals(state)) {
            room.setState(new CheckInState());
        }
        return room;
    }

    private static int countOccurrences(String source, String target) {
        int count = 0;
        int index = 0;
        while ((index = source.indexOf(target, index)) >= 0) {
            count++;
            index += target.length();
        }
        return count;
    }

    private static double recordCheckIn(final Manager manager, final int days, final int roomCode) {
        final double[] amount = new double[1];
        String out = captureOutput(() -> amount[0] = manager.checkIn(days, roomCode));
        assertEquals("Operation: Check In" + SEP
                + "Room: " + roomCode + SEP
                + "Result: Success" + SEP, out);
        return amount[0];
    }

    // ------------------------------------------------------------------
    // Room: room code
    // ------------------------------------------------------------------

    @Test
    public void testSetRoomCodeAcceptsValidCodes() {
        Room room = new Room();
        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());
        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());
        room.setRoomCode(500);
        assertEquals(500, room.getRoomCode());
    }

    @Test
    public void testSetRoomCodeRejectsLowerBoundary() {
        Room room = new Room();
        Throwable t = expectThrow(IllegalArgumentException.class, () -> room.setRoomCode(100));
        assertEquals("Illegal RoomCode: 100", t.getMessage());
        assertEquals(0, room.getRoomCode());

        t = expectThrow(IllegalArgumentException.class, () -> room.setRoomCode(-1));
        assertEquals("Illegal RoomCode: -1", t.getMessage());
        assertEquals(0, room.getRoomCode());
    }

    @Test
    public void testSetRoomCodeRejectsUpperBoundary() {
        Room room = new Room();
        Throwable t = expectThrow(IllegalArgumentException.class, () -> room.setRoomCode(1000));
        assertEquals("Illegal RoomCode: 1000", t.getMessage());
        assertEquals(0, room.getRoomCode());

        t = expectThrow(IllegalArgumentException.class, () -> room.setRoomCode(1001));
        assertEquals("Illegal RoomCode: 1001", t.getMessage());
        assertEquals(0, room.getRoomCode());
    }

    @Test
    public void testSetRoomCodeRejectsCodesContainingDoubleZero() {
        Room room = new Room();
        Throwable t = expectThrow(IllegalArgumentException.class, () -> room.setRoomCode(200));
        assertEquals("Illegal RoomCode: 200", t.getMessage());
        assertEquals(0, room.getRoomCode());

        t = expectThrow(IllegalArgumentException.class, () -> room.setRoomCode(900));
        assertEquals("Illegal RoomCode: 900", t.getMessage());
        assertEquals(0, room.getRoomCode());
    }

    // ------------------------------------------------------------------
    // Room: capacity
    // ------------------------------------------------------------------

    @Test
    public void testSetCapacityAcceptsBoundaryValues() {
        Room room = new Room();
        room.setCapacity(1);
        assertEquals(1, room.getCapacity());
        room.setCapacity(4);
        assertEquals(4, room.getCapacity());
        room.setCapacity(5);
        assertEquals(5, room.getCapacity());
        room.setCapacity(10);
        assertEquals(10, room.getCapacity());
    }

    @Test
    public void testSetCapacityRejectsIllegalValues() {
        Room room = new Room();
        Throwable t = expectThrow(IllegalArgumentException.class, () -> room.setCapacity(0));
        assertEquals("Capacity should between 0~10.", t.getMessage());
        assertEquals(0, room.getCapacity());

        t = expectThrow(IllegalArgumentException.class, () -> room.setCapacity(-1));
        assertEquals("Capacity should between 0~10.", t.getMessage());

        t = expectThrow(IllegalArgumentException.class, () -> room.setCapacity(11));
        assertEquals("Capacity should between 0~10.", t.getMessage());
        assertEquals(0, room.getCapacity());
    }

    // ------------------------------------------------------------------
    // Room: price
    // ------------------------------------------------------------------

    @Test
    public void testSetPriceAcceptsOneAndTwoDecimals() {
        Room room = new Room();
        room.setPrice(100.5);
        assertEquals(100.5, room.getPrice(), 0.0);
        room.setPrice(100.25);
        assertEquals(100.25, room.getPrice(), 0.0);
        room.setPrice(100.0);
        assertEquals(100.0, room.getPrice(), 0.0);
    }

    @Test
    public void testSetPriceRejectsZeroAndNegative() {
        Room room = new Room();
        Throwable t = expectThrow(IllegalArgumentException.class, () -> room.setPrice(0.0));
        assertEquals("Price cannot less than zero: 0.0", t.getMessage());
        assertEquals(0.0, room.getPrice(), 0.0);

        t = expectThrow(IllegalArgumentException.class, () -> room.setPrice(-1.5));
        assertEquals("Price cannot less than zero: -1.5", t.getMessage());
        assertEquals(0.0, room.getPrice(), 0.0);
    }

    @Test
    public void testSetPriceRejectsThreeDecimals() {
        Room room = new Room();
        Throwable t = expectThrow(IllegalArgumentException.class, () -> room.setPrice(100.125));
        assertEquals("Price length is wrong: 100.125", t.getMessage());
        assertEquals(0.0, room.getPrice(), 0.0);

        t = expectThrow(IllegalArgumentException.class, () -> room.setPrice(0.001));
        assertEquals("Price length is wrong: 0.001", t.getMessage());
        assertEquals(0.0, room.getPrice(), 0.0);
    }

    // ------------------------------------------------------------------
    // Room: type, constructor, toString
    // ------------------------------------------------------------------

    @Test
    public void testRoomTypeValidation() {
        assertTrue(RoomType.isRoomType(RoomType.STANDARD));
        assertTrue(RoomType.isRoomType(RoomType.ADVANCED));
        assertTrue(RoomType.isRoomType(RoomType.DELUXE));
        assertFalse(RoomType.isRoomType("Suite"));
        assertFalse(RoomType.isRoomType("standard room"));
        assertFalse(RoomType.isRoomType(""));
        assertFalse(RoomType.isRoomType(null));
    }

    @Test
    public void testRoomConstructorWithValidArguments() {
        Room room = new Room(101, RoomType.ADVANCED, 4, 240.0);
        assertEquals(101, room.getRoomCode());
        assertEquals(RoomType.ADVANCED, room.getType());
        assertEquals(4, room.getCapacity());
        assertEquals(240.0, room.getPrice(), 1e-9);
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testRoomConstructorRejectsIllegalArguments() {
        Throwable t = expectThrow(IllegalArgumentException.class,
                () -> new Room(100, RoomType.STANDARD, 1, 100.0));
        assertEquals("Illegal RoomCode: 100", t.getMessage());

        t = expectThrow(IllegalArgumentException.class,
                () -> new Room(101, "Suite", 1, 100.0));
        assertEquals("Type not exists: Suite", t.getMessage());

        t = expectThrow(IllegalArgumentException.class,
                () -> new Room(101, RoomType.STANDARD, 0, 100.0));
        assertEquals("Capacity should between 0~10.", t.getMessage());

        t = expectThrow(IllegalArgumentException.class,
                () -> new Room(101, RoomType.STANDARD, 1, 0.0));
        assertEquals("Price cannot less than zero: 0.0", t.getMessage());

        t = expectThrow(IllegalArgumentException.class,
                () -> new Room(101, RoomType.STANDARD, 1, 100.125));
        assertEquals("Price length is wrong: 100.125", t.getMessage());
    }

    @Test
    public void testRoomToString() {
        Room room = new Room(101, RoomType.STANDARD, 2, 120.0);
        assertEquals("RoomCode: 101" + SEP
                + "RoomType: Standard Room" + SEP
                + "Capacity: 2" + SEP
                + "RoomState: Free" + SEP
                + "Price: 120.0" + SEP, room.toString());
    }

    // ------------------------------------------------------------------
    // states: 3 states x 4 operations = 12 combinations
    // ------------------------------------------------------------------

    @Test
    public void testFreeBookSucceeds() {
        final Room room = roomInState("Free");
        String out = captureOutput(() -> room.book());
        assertEquals("Operation: Book Room" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof BookedState);
        assertEquals("RoomState: Booked", room.getState().toString());
    }

    @Test
    public void testFreeUnsubscribeRejected() {
        final Room room = roomInState("Free");
        Throwable t = expectThrow(IllegalStateException.class, () -> room.unsubscribe());
        assertEquals("Cannot unsubscribe under current state, RoomState: Free", t.getMessage());
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testFreeCheckInSucceeds() {
        final Room room = roomInState("Free");
        String out = captureOutput(() -> room.checkIn());
        assertEquals("Operation: Check In" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof CheckInState);
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testFreeCheckOutRejected() {
        final Room room = roomInState("Free");
        Throwable t = expectThrow(IllegalStateException.class, () -> room.checkOut());
        assertEquals("Cannot check out under current state, RoomState: Free", t.getMessage());
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testBookedBookRejected() {
        final Room room = roomInState("Booked");
        Throwable t = expectThrow(IllegalStateException.class, () -> room.book());
        assertEquals("Cannot book under current state, RoomState: Booked", t.getMessage());
        assertTrue(room.getState() instanceof BookedState);
    }

    @Test
    public void testBookedUnsubscribeSucceeds() {
        final Room room = roomInState("Booked");
        String out = captureOutput(() -> room.unsubscribe());
        assertEquals("Operation: Unsubscribe" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof FreeTimeState);
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testBookedCheckInSucceeds() {
        final Room room = roomInState("Booked");
        String out = captureOutput(() -> room.checkIn());
        assertEquals("Operation: Check In" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof CheckInState);
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testBookedCheckOutRejected() {
        final Room room = roomInState("Booked");
        Throwable t = expectThrow(IllegalStateException.class, () -> room.checkOut());
        assertEquals("Cannot check out under current state, RoomState: Booked", t.getMessage());
        assertTrue(room.getState() instanceof BookedState);
    }

    @Test
    public void testCheckInBookRejected() {
        final Room room = roomInState("CheckIn");
        Throwable t = expectThrow(IllegalStateException.class, () -> room.book());
        assertEquals("Cannot book under current state, RoomState: CheckIn", t.getMessage());
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void testCheckInUnsubscribeRejected() {
        final Room room = roomInState("CheckIn");
        Throwable t = expectThrow(IllegalStateException.class, () -> room.unsubscribe());
        assertEquals("Cannot unsubscribe under current state, RoomState: CheckIn", t.getMessage());
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void testCheckInCheckInRejected() {
        final Room room = roomInState("CheckIn");
        Throwable t = expectThrow(IllegalStateException.class, () -> room.checkIn());
        assertEquals("Cannot check in under current state, RoomState: CheckIn", t.getMessage());
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void testCheckInCheckOutSucceeds() {
        final Room room = roomInState("CheckIn");
        String out = captureOutput(() -> room.checkOut());
        assertEquals("Operation: Check Out" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof FreeTimeState);
        assertEquals("RoomState: Free", room.getState().toString());
    }

    // ------------------------------------------------------------------
    // Hotel: addRoom
    // ------------------------------------------------------------------

    @Test
    public void testAddRoomComputesPriceByTypeAndCapacity() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.STANDARD, 102, 4);
        Hotel.addRoom(RoomType.ADVANCED, 103, 1);
        Hotel.addRoom(RoomType.ADVANCED, 104, 4);
        Hotel.addRoom(RoomType.DELUXE, 105, 1);
        Hotel.addRoom(RoomType.DELUXE, 106, 4);

        assertEquals(6, Hotel.rooms.size());
        assertEquals(100.0, Hotel.rooms.get(0).getPrice(), 1e-9);
        assertEquals(160.0, Hotel.rooms.get(1).getPrice(), 1e-9);
        assertEquals(150.0, Hotel.rooms.get(2).getPrice(), 1e-9);
        assertEquals(240.0, Hotel.rooms.get(3).getPrice(), 1e-9);
        assertEquals(200.0, Hotel.rooms.get(4).getPrice(), 1e-9);
        assertEquals(320.0, Hotel.rooms.get(5).getPrice(), 1e-9);

        assertEquals(RoomType.ADVANCED, Hotel.rooms.get(3).getType());
        assertEquals(4, Hotel.rooms.get(3).getCapacity());
        assertEquals("RoomState: Free", Hotel.rooms.get(3).getState().toString());
    }

    @Test
    public void testAddRoomAcceptsCapacityAboveDocumentedLimit() {
        // 文档注释要求人数限定在4人以内，实现只受 Room.setCapacity 的 1~10 限制
        Hotel.addRoom(RoomType.STANDARD, 107, 5);
        Hotel.addRoom(RoomType.STANDARD, 108, 10);

        assertEquals(2, Hotel.rooms.size());
        assertEquals(5, Hotel.rooms.get(0).getCapacity());
        assertEquals(180.0, Hotel.rooms.get(0).getPrice(), 1e-9);
        assertEquals(10, Hotel.rooms.get(1).getCapacity());
        assertEquals(280.0, Hotel.rooms.get(1).getPrice(), 1e-9);
    }

    @Test
    public void testAddRoomRejectsDuplicateRoomCode() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Throwable t = expectThrow(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.DELUXE, 101, 2));
        assertEquals("Room Exist:101", t.getMessage());
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void testAddRoomRejectsInvalidType() {
        Throwable t = expectThrow(IllegalArgumentException.class,
                () -> Hotel.addRoom("Suite", 101, 2));
        assertEquals("Type not exists: Suite", t.getMessage());
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomRejectsInvalidCapacity() {
        Throwable t = expectThrow(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 101, 0));
        assertEquals("Capacity should between 0~10.", t.getMessage());

        t = expectThrow(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 102, 11));
        assertEquals("Capacity should between 0~10.", t.getMessage());
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomRejectsInvalidRoomCode() {
        Throwable t = expectThrow(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 100, 1));
        assertEquals("Illegal RoomCode: 100", t.getMessage());

        t = expectThrow(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 1000, 1));
        assertEquals("Illegal RoomCode: 1000", t.getMessage());

        t = expectThrow(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 200, 1));
        assertEquals("Illegal RoomCode: 200", t.getMessage());
        assertTrue(Hotel.rooms.isEmpty());
    }

    // ------------------------------------------------------------------
    // Hotel: removeRoomFromList
    // ------------------------------------------------------------------

    @Test
    public void testRemoveRoomFromList() {
        addRoom(101, RoomType.STANDARD, 2, 120.0);
        addRoom(102, RoomType.STANDARD, 2, 120.0);

        Hotel.removeRoomFromList(101);
        assertEquals(1, Hotel.rooms.size());
        assertEquals(102, Hotel.rooms.get(0).getRoomCode());
    }

    @Test
    public void testRemoveNonExistingRoomThrows() {
        Throwable t = expectThrow(IllegalArgumentException.class,
                () -> Hotel.removeRoomFromList(101));
        assertEquals("Room not Exist:101", t.getMessage());
    }

    @Test
    public void testRemoveNonFreeRoomIsNotRejectedByImplementation() {
        // 文档注释要求非空闲房间必须抛异常，实现未做状态校验
        final Room room = addRoom(101, RoomType.STANDARD, 2, 120.0);
        captureOutput(() -> room.book());
        Hotel.removeRoomFromList(101);
        assertTrue(Hotel.rooms.isEmpty());
    }

    // ------------------------------------------------------------------
    // Hotel: queryRoom / printAllRoomsInfo / getFreeRooms / main
    // ------------------------------------------------------------------

    @Test
    public void testQueryRoomPrintsRoomInfo() {
        addRoom(101, RoomType.STANDARD, 2, 120.0);
        String out = captureOutput(() -> Hotel.queryRoom(101));
        assertEquals("RoomCode: 101" + SEP
                + "RoomType: Standard Room" + SEP
                + "Capacity: 2" + SEP
                + "RoomState: Free" + SEP
                + "Price: 120.0" + SEP, out);
    }

    @Test
    public void testQueryUnknownRoomThrows() {
        Throwable t = expectThrow(IllegalArgumentException.class, () -> Hotel.queryRoom(101));
        assertEquals("Room not exist: 101", t.getMessage());
    }

    @Test
    public void testPrintAllRoomsInfoSortOrder() {
        addRoom(301, RoomType.STANDARD, 2, 120.0);
        addRoom(302, RoomType.ADVANCED, 3, 180.0);
        addRoom(303, RoomType.DELUXE, 4, 320.0);
        Room booked = addRoom(401, RoomType.STANDARD, 2, 120.0);
        booked.setState(new BookedState());
        Room checkIn = addRoom(402, RoomType.ADVANCED, 3, 180.0);
        checkIn.setState(new CheckInState());

        String out = captureOutput(() -> Hotel.printAllRoomsInfo());

        assertEquals(5, countOccurrences(out, "RoomCode: "));
        int deluxe = out.indexOf("RoomCode: 303");
        int advanced = out.indexOf("RoomCode: 302");
        int standard = out.indexOf("RoomCode: 301");
        int checkInIndex = out.indexOf("RoomCode: 402");
        int bookedIndex = out.indexOf("RoomCode: 401");

        assertTrue(deluxe >= 0 && deluxe < advanced);
        assertTrue(advanced < standard);
        assertTrue(standard < checkInIndex);
        // 文档注释要求 空闲 -> 预定 -> 入住，实现按状态权重降序得到 空闲 -> 入住 -> 预定
        assertTrue(checkInIndex < bookedIndex);
    }

    @Test
    public void testGetFreeRoomsSortOrder() {
        addRoom(305, RoomType.STANDARD, 2, 120.0);
        addRoom(306, RoomType.STANDARD, 2, 140.0);
        addRoom(302, RoomType.ADVANCED, 3, 180.0);
        addRoom(303, RoomType.DELUXE, 4, 320.0);
        addRoom(304, RoomType.DELUXE, 4, 300.0);
        Room booked = addRoom(307, RoomType.STANDARD, 2, 200.0);
        booked.setState(new BookedState());

        List<Room> freeRooms = Hotel.getFreeRooms();
        assertEquals(5, freeRooms.size());
        int[] expected = {303, 304, 302, 306, 305};
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], freeRooms.get(i).getRoomCode());
        }

        // 文档注释说会打印返回的列表，实现并未打印
        String out = captureOutput(() -> Hotel.getFreeRooms());
        assertEquals("", out);
    }

    @Test
    public void testHotelMainPrintsMaxValue() {
        String out = captureOutput(() -> Hotel.main(new String[0]));
        assertEquals(Integer.MAX_VALUE + SEP, out);
    }

    // ------------------------------------------------------------------
    // Manager: checkIn
    // ------------------------------------------------------------------

    @Test
    public void testCheckInOneDay() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        assertEquals(120.0, recordCheckIn(new Manager(), 1, 101), 1e-6);
        assertEquals("RoomState: CheckIn", Hotel.rooms.get(0).getState().toString());
    }

    @Test
    public void testCheckInThreeDays() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        assertEquals(360.0, recordCheckIn(new Manager(), 3, 101), 1e-6);
        assertEquals("RoomState: CheckIn", Hotel.rooms.get(0).getState().toString());
    }

    @Test
    public void testCheckInFourDaysAppliesDiscount() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        assertEquals(432.0, recordCheckIn(new Manager(), 4, 101), 1e-6);
        assertEquals("RoomState: CheckIn", Hotel.rooms.get(0).getState().toString());
    }

    @Test
    public void testCheckInSevenDaysAppliesDiscount() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        assertEquals(756.0, recordCheckIn(new Manager(), 7, 101), 1e-6);
        assertEquals("RoomState: CheckIn", Hotel.rooms.get(0).getState().toString());
    }

    @Test
    public void testCheckInEightDaysAppliesBiggerDiscount() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        assertEquals(768.0, recordCheckIn(new Manager(), 8, 101), 1e-6);
        assertEquals("RoomState: CheckIn", Hotel.rooms.get(0).getState().toString());
    }

    @Test
    public void testCheckInZeroDaysRejected() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        final Manager manager = new Manager();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream original = System.out;
        Throwable t = null;
        try {
            System.setOut(new PrintStream(baos));
            t = expectThrow(IllegalArgumentException.class, () -> manager.checkIn(0, 101));
        } finally {
            System.setOut(original);
        }
        assertEquals("Days should larger than zero.", t.getMessage());
        assertEquals("Operation: Check In" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, baos.toString());
        // 实现先办理入住再校验天数，非法天数也会改变房间状态
        assertEquals("RoomState: CheckIn", Hotel.rooms.get(0).getState().toString());
    }

    @Test
    public void testCheckInNegativeDaysRejected() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        final Manager manager = new Manager();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream original = System.out;
        Throwable t = null;
        try {
            System.setOut(new PrintStream(baos));
            t = expectThrow(IllegalArgumentException.class, () -> manager.checkIn(-1, 101));
        } finally {
            System.setOut(original);
        }
        assertEquals("Days should larger than zero.", t.getMessage());
        assertEquals("RoomState: CheckIn", Hotel.rooms.get(0).getState().toString());
    }

    @Test
    public void testCheckInUnknownRoomThrowsNullPointerException() {
        Manager manager = new Manager();
        Throwable t = expectThrow(NullPointerException.class, () -> manager.checkIn(1, 101));
        assertEquals("Room not exists: 101", t.getMessage());
    }

    @Test
    public void testCheckInNonFreeRoomThrows() {
        final Room room = addRoom(101, RoomType.STANDARD, 2, 120.0);
        captureOutput(() -> room.book());
        Manager manager = new Manager();
        Throwable t = expectThrow(IllegalStateException.class, () -> manager.checkIn(1, 101));
        assertEquals("Cannot check in under current state, RoomState: Booked", t.getMessage());
        assertEquals("RoomState: Booked", Hotel.rooms.get(0).getState().toString());
    }

    // ------------------------------------------------------------------
    // Manager: transferPrice
    // ------------------------------------------------------------------

    @Test
    public void testTransferPriceBasicValues() {
        Manager manager = new Manager();
        assertEquals("I", manager.transferPrice(1));
        assertEquals("III", manager.transferPrice(3));
        assertEquals("IV", manager.transferPrice(4));
        assertEquals("IX", manager.transferPrice(9));
        assertEquals("M", manager.transferPrice(1000));
        assertEquals("MCMXCIV", manager.transferPrice(1994));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999));
        assertEquals("", manager.transferPrice(0));
        assertNull(manager.transferPrice(-1));
        assertNull(manager.transferPrice(4000));
    }

    @Test
    public void testTransferPriceRounding() {
        Manager manager = new Manager();
        assertEquals("I", manager.transferPrice(1.4));
        assertEquals("III", manager.transferPrice(2.6));
        assertEquals("V", manager.transferPrice(4.5));
        assertEquals("", manager.transferPrice(0.4));
        assertNull(manager.transferPrice(3999.6));
    }
}

package net.mooctest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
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

    private interface Action {
        void run() throws Exception;
    }

    @Before
    public void setUp() {
        new Hotel();
    }

    private String capture(Action action) throws Exception {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(buffer, true));
            action.run();
        } finally {
            System.out.flush();
            System.setOut(original);
        }
        return buffer.toString();
    }

    private void assertThrows(Class<? extends Throwable> expected, String expectedMessage, Action action) {
        try {
            action.run();
        } catch (Throwable t) {
            assertTrue("Expected " + expected.getName() + " but was " + t.getClass().getName(),
                    expected.isInstance(t));
            if (expectedMessage != null) {
                assertEquals(expectedMessage, t.getMessage());
            }
            return;
        }
        fail("Expected " + expected.getName() + " to be thrown");
    }

    private Room roomByCode(int code) {
        for (Room r : Hotel.rooms) {
            if (r.getRoomCode() == code) {
                return r;
            }
        }
        return null;
    }

    // ==================== Room ====================

    @Test
    public void testRoomDefaultConstructor() {
        Room room = new Room();
        assertEquals(0, room.getRoomCode());
        assertNull(room.getType());
        assertEquals(0, room.getCapacity());
        assertEquals(0.0, room.getPrice(), 0.0);
        assertNotNull(room.getState());
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testRoomConstructorAndGetters() {
        Room room = new Room(101, RoomType.STANDARD, 2, 120.5);
        assertEquals(101, room.getRoomCode());
        assertEquals("Standard Room", room.getType());
        assertEquals(2, room.getCapacity());
        assertEquals(120.5, room.getPrice(), 0.000001);
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testRoomToString() {
        Room room = new Room(101, RoomType.STANDARD, 2, 120.5);
        String expected = "RoomCode: 101" + SEP
                + "RoomType: Standard Room" + SEP
                + "Capacity: 2" + SEP
                + "RoomState: Free" + SEP
                + "Price: 120.5" + SEP;
        assertEquals(expected, room.toString());
    }

    @Test
    public void testSetRoomCodeValid() {
        Room room = new Room();
        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());
        room.setRoomCode(110);
        assertEquals(110, room.getRoomCode());
        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());
    }

    @Test
    public void testSetRoomCodeInvalid() {
        final Room room = new Room();
        assertThrows(IllegalArgumentException.class, "Illegal RoomCode: 100", () -> room.setRoomCode(100));
        assertThrows(IllegalArgumentException.class, "Illegal RoomCode: 1000", () -> room.setRoomCode(1000));
        assertThrows(IllegalArgumentException.class, "Illegal RoomCode: 200", () -> room.setRoomCode(200));
        assertThrows(IllegalArgumentException.class, "Illegal RoomCode: -100", () -> room.setRoomCode(-100));
        assertEquals(0, room.getRoomCode());
    }

    @Test
    public void testSetTypeValid() {
        Room room = new Room();
        room.setType(RoomType.STANDARD);
        assertEquals("Standard Room", room.getType());
        room.setType(RoomType.ADVANCED);
        assertEquals("Advanced Room", room.getType());
        room.setType(RoomType.DELUXE);
        assertEquals("Deluxe Room", room.getType());
    }

    @Test
    public void testSetTypeInvalid() {
        final Room room = new Room();
        assertThrows(IllegalArgumentException.class, "Type not exists: Suite", () -> room.setType("Suite"));
        assertThrows(IllegalArgumentException.class, "Type not exists: null", () -> room.setType(null));
        assertNull(room.getType());
    }

    @Test
    public void testSetCapacityValid() {
        Room room = new Room();
        room.setCapacity(1);
        assertEquals(1, room.getCapacity());
        room.setCapacity(10);
        assertEquals(10, room.getCapacity());
    }

    @Test
    public void testSetCapacityInvalid() {
        final Room room = new Room();
        assertThrows(IllegalArgumentException.class, "Capacity should between 0~10.", () -> room.setCapacity(0));
        assertThrows(IllegalArgumentException.class, "Capacity should between 0~10.", () -> room.setCapacity(11));
        assertEquals(0, room.getCapacity());
    }

    @Test
    public void testSetPriceValid() {
        Room room = new Room();
        room.setPrice(120.55);
        assertEquals(120.55, room.getPrice(), 0.000001);
        room.setPrice(100);
        assertEquals(100.0, room.getPrice(), 0.000001);
    }

    @Test
    public void testSetPriceInvalid() {
        final Room room = new Room();
        assertThrows(IllegalArgumentException.class, "Price cannot less than zero: 0.0", () -> room.setPrice(0.0));
        assertThrows(IllegalArgumentException.class, "Price cannot less than zero: -1.5", () -> room.setPrice(-1.5));
        assertThrows(IllegalArgumentException.class, "Price length is wrong: 10.123", () -> room.setPrice(10.123));
        assertEquals(0.0, room.getPrice(), 0.0);
    }

    @Test
    public void testFreeStateBook() throws Exception {
        final Room room = new Room(101, RoomType.STANDARD, 2, 120.0);
        String out = capture(() -> room.book());
        assertEquals("Operation: Book Room" + SEP + "Room: 101" + SEP + "Result: Success" + SEP, out);
        assertEquals("RoomState: Booked", room.getState().toString());
    }

    @Test
    public void testFreeStateCheckIn() throws Exception {
        final Room room = new Room(102, RoomType.STANDARD, 2, 120.0);
        String out = capture(() -> room.checkIn());
        assertEquals("Operation: Check In" + SEP + "Room: 102" + SEP + "Result: Success" + SEP, out);
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testFreeStateIllegalOperations() throws Exception {
        final Room room = new Room(103, RoomType.STANDARD, 2, 120.0);
        assertThrows(IllegalStateException.class, "Cannot check out under current state, RoomState: Free",
                () -> capture(() -> room.checkOut()));
        assertThrows(IllegalStateException.class, "Cannot unsubscribe under current state, RoomState: Free",
                () -> capture(() -> room.unsubscribe()));
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testBookedStateUnsubscribe() throws Exception {
        final Room room = new Room(101, RoomType.STANDARD, 2, 120.0);
        capture(() -> room.book());
        String out = capture(() -> room.unsubscribe());
        assertEquals("Operation: Unsubscribe" + SEP + "Room: 101" + SEP + "Result: Success" + SEP, out);
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testBookedStateCheckIn() throws Exception {
        final Room room = new Room(101, RoomType.STANDARD, 2, 120.0);
        capture(() -> room.book());
        String out = capture(() -> room.checkIn());
        assertEquals("Operation: Check In" + SEP + "Room: 101" + SEP + "Result: Success" + SEP, out);
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void testBookedStateIllegalOperations() throws Exception {
        final Room room = new Room(101, RoomType.STANDARD, 2, 120.0);
        capture(() -> room.book());
        assertThrows(IllegalStateException.class, "Cannot book under current state, RoomState: Booked",
                () -> capture(() -> room.book()));
        assertThrows(IllegalStateException.class, "Cannot check out under current state, RoomState: Booked",
                () -> capture(() -> room.checkOut()));
        assertEquals("RoomState: Booked", room.getState().toString());
    }

    @Test
    public void testCheckInStateCheckOut() throws Exception {
        final Room room = new Room(101, RoomType.STANDARD, 2, 120.0);
        capture(() -> room.checkIn());
        String out = capture(() -> room.checkOut());
        assertEquals("Operation: Check Out" + SEP + "Room: 101" + SEP + "Result: Success" + SEP, out);
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void testCheckInStateIllegalOperations() throws Exception {
        final Room room = new Room(101, RoomType.STANDARD, 2, 120.0);
        capture(() -> room.checkIn());
        assertThrows(IllegalStateException.class, "Cannot book under current state, RoomState: CheckIn",
                () -> capture(() -> room.book()));
        assertThrows(IllegalStateException.class, "Cannot unsubscribe under current state, RoomState: CheckIn",
                () -> capture(() -> room.unsubscribe()));
        assertThrows(IllegalStateException.class, "Cannot check in under current state, RoomState: CheckIn",
                () -> capture(() -> room.checkIn()));
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    // ==================== Hotel ====================

    @Test
    public void testNewHotelClearsRoomList() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        assertEquals(1, Hotel.rooms.size());
        new Hotel();
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testQueryRoom() throws Exception {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        String expected = "RoomCode: 101" + SEP
                + "RoomType: Standard Room" + SEP
                + "Capacity: 2" + SEP
                + "RoomState: Free" + SEP
                + "Price: 120.0" + SEP;
        assertEquals(expected, capture(() -> Hotel.queryRoom(101)));
    }

    @Test
    public void testQueryRoomNotExist() {
        assertThrows(IllegalArgumentException.class, "Room not exist: 101", () -> Hotel.queryRoom(101));
    }

    @Test
    public void testAddRoomPriceByType() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.ADVANCED, 102, 2);
        Hotel.addRoom(RoomType.DELUXE, 103, 4);
        assertEquals(3, Hotel.rooms.size());

        Room standard = roomByCode(101);
        assertNotNull(standard);
        assertEquals("Standard Room", standard.getType());
        assertEquals(1, standard.getCapacity());
        assertEquals(100.0, standard.getPrice(), 0.000001);
        assertEquals("RoomState: Free", standard.getState().toString());

        Room advanced = roomByCode(102);
        assertNotNull(advanced);
        assertEquals("Advanced Room", advanced.getType());
        assertEquals(2, advanced.getCapacity());
        assertEquals(180.0, advanced.getPrice(), 0.000001);

        Room deluxe = roomByCode(103);
        assertNotNull(deluxe);
        assertEquals("Deluxe Room", deluxe.getType());
        assertEquals(4, deluxe.getCapacity());
        assertEquals(320.0, deluxe.getPrice(), 0.000001);
    }

    @Test
    public void testAddRoomDuplicate() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        assertThrows(IllegalArgumentException.class, "Room Exist:101",
                () -> Hotel.addRoom(RoomType.DELUXE, 101, 2));
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void testAddRoomIllegalType() {
        assertThrows(IllegalArgumentException.class, "Type not exists: Suite",
                () -> Hotel.addRoom("Suite", 101, 2));
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomIllegalRoomCode() {
        assertThrows(IllegalArgumentException.class, "Illegal RoomCode: 100",
                () -> Hotel.addRoom(RoomType.STANDARD, 100, 2));
        assertThrows(IllegalArgumentException.class, "Illegal RoomCode: 1000",
                () -> Hotel.addRoom(RoomType.STANDARD, 1000, 2));
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomIllegalCapacity() {
        assertThrows(IllegalArgumentException.class, "Capacity should between 0~10.",
                () -> Hotel.addRoom(RoomType.STANDARD, 101, 0));
        assertThrows(IllegalArgumentException.class, "Capacity should between 0~10.",
                () -> Hotel.addRoom(RoomType.STANDARD, 102, 11));
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomCapacityAboveDocumentedLimit() {
        // 文档要求人数限定在4人以内，但实现未做该限制
        Hotel.addRoom(RoomType.STANDARD, 103, 5);
        assertEquals(1, Hotel.rooms.size());
        assertEquals(180.0, roomByCode(103).getPrice(), 0.000001);
    }

    @Test
    public void testRemoveRoomFromList() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        Hotel.removeRoomFromList(101);
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testRemoveRoomNotExist() {
        assertThrows(IllegalArgumentException.class, "Room not Exist:101",
                () -> Hotel.removeRoomFromList(101));
    }

    @Test
    public void testRemoveRoomNotFree() throws Exception {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        final Room room = roomByCode(101);
        capture(() -> room.book());
        // 文档要求非空闲状态的房间不可删除，但实现未做该状态校验
        Hotel.removeRoomFromList(101);
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testPrintAllRoomsInfoSorting() throws Exception {
        Hotel.addRoom(RoomType.STANDARD, 201, 2); // 120.0 -> Free
        Hotel.addRoom(RoomType.ADVANCED, 202, 2); // 180.0 -> Free
        Hotel.addRoom(RoomType.DELUXE, 203, 2);   // 240.0 -> Booked
        Hotel.addRoom(RoomType.STANDARD, 204, 2); // 120.0 -> CheckIn

        final Room r203 = roomByCode(203);
        final Room r204 = roomByCode(204);
        capture(() -> r203.book());
        capture(() -> r204.checkIn());

        String out = capture(() -> Hotel.printAllRoomsInfo());

        StringBuilder expected = new StringBuilder();
        expected.append("RoomCode: 202").append(SEP)
                .append("RoomType: Advanced Room").append(SEP)
                .append("Capacity: 2").append(SEP)
                .append("RoomState: Free").append(SEP)
                .append("Price: 180.0").append(SEP);
        expected.append("RoomCode: 201").append(SEP)
                .append("RoomType: Standard Room").append(SEP)
                .append("Capacity: 2").append(SEP)
                .append("RoomState: Free").append(SEP)
                .append("Price: 120.0").append(SEP);
        expected.append("RoomCode: 204").append(SEP)
                .append("RoomType: Standard Room").append(SEP)
                .append("Capacity: 2").append(SEP)
                .append("RoomState: CheckIn").append(SEP)
                .append("Price: 120.0").append(SEP);
        expected.append("RoomCode: 203").append(SEP)
                .append("RoomType: Deluxe Room").append(SEP)
                .append("Capacity: 2").append(SEP)
                .append("RoomState: Booked").append(SEP)
                .append("Price: 240.0").append(SEP);

        assertEquals(expected.toString(), out);
    }

    @Test
    public void testGetFreeRooms() throws Exception {
        Hotel.addRoom(RoomType.STANDARD, 301, 1); // 100.0
        Hotel.addRoom(RoomType.DELUXE, 302, 2);   // 240.0
        Hotel.addRoom(RoomType.ADVANCED, 303, 2); // 180.0
        Hotel.addRoom(RoomType.DELUXE, 304, 3);   // 280.0 -> Booked

        final Room r304 = roomByCode(304);
        capture(() -> r304.book());

        List<Room> free = Hotel.getFreeRooms();
        assertEquals(3, free.size());
        assertEquals(302, free.get(0).getRoomCode());
        assertEquals(303, free.get(1).getRoomCode());
        assertEquals(301, free.get(2).getRoomCode());
        for (Room r : free) {
            assertEquals("RoomState: Free", r.getState().toString());
        }
    }

    @Test
    public void testMain() throws Exception {
        assertEquals(Integer.MAX_VALUE + SEP, capture(() -> Hotel.main(new String[0])));
    }

    // ==================== Manager ====================

    @Test
    public void testManagerCheckInWithoutDiscount() throws Exception {
        Hotel.addRoom(RoomType.STANDARD, 101, 2); // 120.0
        final Manager manager = new Manager();
        final double[] result = new double[1];
        String out = capture(() -> result[0] = manager.checkIn(3, 101));
        assertEquals(360.0, result[0], 0.000001);
        assertEquals("Operation: Check In" + SEP + "Room: 101" + SEP + "Result: Success" + SEP, out);
        assertEquals("RoomState: CheckIn", roomByCode(101).getState().toString());
    }

    @Test
    public void testManagerCheckInDiscount() throws Exception {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        Hotel.addRoom(RoomType.STANDARD, 102, 2);
        Hotel.addRoom(RoomType.STANDARD, 103, 2);
        Hotel.addRoom(RoomType.STANDARD, 104, 2);
        final Manager manager = new Manager();
        final double[] r = new double[4];
        capture(() -> r[0] = manager.checkIn(1, 101));
        capture(() -> r[1] = manager.checkIn(4, 102));
        capture(() -> r[2] = manager.checkIn(7, 103));
        capture(() -> r[3] = manager.checkIn(8, 104));
        assertEquals(120.0, r[0], 0.000001);
        assertEquals(432.0, r[1], 0.000001);
        assertEquals(756.0, r[2], 0.000001);
        assertEquals(768.0, r[3], 0.000001);
    }

    @Test
    public void testManagerCheckInRoomNotExist() {
        final Manager manager = new Manager();
        assertThrows(NullPointerException.class, "Room not exists: 101", () -> manager.checkIn(2, 101));
    }

    @Test
    public void testManagerCheckInNonPositiveDays() throws Exception {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        Hotel.addRoom(RoomType.STANDARD, 102, 2);
        final Manager manager = new Manager();
        assertThrows(IllegalArgumentException.class, "Days should larger than zero.",
                () -> capture(() -> manager.checkIn(0, 101)));
        assertThrows(IllegalArgumentException.class, "Days should larger than zero.",
                () -> capture(() -> manager.checkIn(-3, 102)));
        // 缺陷：天数校验发生在办理入住之后，非法天数依然把房间置为已入住
        assertEquals("RoomState: CheckIn", roomByCode(101).getState().toString());
        assertEquals("RoomState: CheckIn", roomByCode(102).getState().toString());
    }

    @Test
    public void testManagerCheckInAlreadyOccupied() throws Exception {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        final Manager manager = new Manager();
        capture(() -> manager.checkIn(1, 101));
        assertThrows(IllegalStateException.class, "Cannot check in under current state, RoomState: CheckIn",
                () -> capture(() -> manager.checkIn(1, 101)));
    }

    @Test
    public void testTransferPrice() {
        Manager manager = new Manager();
        assertEquals("I", manager.transferPrice(1));
        assertEquals("III", manager.transferPrice(3));
        assertEquals("IV", manager.transferPrice(4));
        assertEquals("IX", manager.transferPrice(9));
        assertEquals("XIV", manager.transferPrice(14));
        assertEquals("XL", manager.transferPrice(40));
        assertEquals("XC", manager.transferPrice(90));
        assertEquals("CD", manager.transferPrice(400));
        assertEquals("CM", manager.transferPrice(900));
        assertEquals("M", manager.transferPrice(1000));
        assertEquals("MCMXCIV", manager.transferPrice(1994));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999));
        assertEquals("", manager.transferPrice(0));
    }

    @Test
    public void testTransferPriceRounding() {
        Manager manager = new Manager();
        assertEquals("IV", manager.transferPrice(3.5));
        assertEquals("III", manager.transferPrice(3.4));
        assertEquals("CC", manager.transferPrice(199.6));
        assertEquals("", manager.transferPrice(-0.4));
    }

    @Test
    public void testTransferPriceOutOfRange() {
        Manager manager = new Manager();
        assertNull(manager.transferPrice(4000));
        assertNull(manager.transferPrice(-1));
        assertNull(manager.transferPrice(3999.6));
        assertNull(manager.transferPrice(Integer.MAX_VALUE));
    }
}

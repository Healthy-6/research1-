package net.mooctest;

import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static org.junit.Assert.*;

public class ExpTest {

    private static final String SEP = System.getProperty("line.separator");

    @Before
    public void setUp() {
        new Hotel();
    }

    private static <T extends Throwable> T assertThrows(Class<T> expected, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return expected.cast(t);
            }
            throw new AssertionError("Expected " + expected.getName() + " but got " + t, t);
        }
        throw new AssertionError("Expected " + expected.getName() + " but nothing was thrown");
    }

    private static String capture(Runnable action) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintStream old = System.out;
        try {
            System.setOut(new PrintStream(out));
            action.run();
        } finally {
            System.setOut(old);
        }
        return out.toString();
    }

    private static Room findRoom(int code) {
        for (Room r : Hotel.rooms) {
            if (r.getRoomCode() == code) {
                return r;
            }
        }
        return null;
    }

    private static void assertBefore(String text, String first, String second) {
        int i = text.indexOf(first);
        int j = text.indexOf(second);
        assertTrue("Missing text: " + first, i >= 0);
        assertTrue("Missing text: " + second, j >= 0);
        assertTrue(first + " should appear before " + second, i < j);
    }

    private static double checkInWithCapture(Manager manager, int days, int roomCode) {
        final double[] result = new double[1];
        String out = capture(() -> {
            result[0] = manager.checkIn(days, roomCode);
        });
        assertTrue(out.contains("Operation: Check In"));
        assertTrue(out.contains("Room: " + roomCode));
        return result[0];
    }

    @Test
    public void roomDefaultConstructorInitializesFreeState() {
        Room room = new Room();
        assertNotNull(room.getState());
        assertTrue(room.getState() instanceof FreeTimeState);
        assertEquals("RoomState: Free", room.getState().toString());
    }

    @Test
    public void roomConstructorStoresAllFields() {
        Room room = new Room(101, RoomType.STANDARD, 2, 100.0);
        assertEquals(101, room.getRoomCode());
        assertEquals(RoomType.STANDARD, room.getType());
        assertEquals(2, room.getCapacity());
        assertEquals(100.0, room.getPrice(), 1e-9);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void roomSetRoomCodeRejectsIllegalValues() {
        Room room = new Room();
        assertThrows(IllegalArgumentException.class, () -> room.setRoomCode(100));
        assertThrows(IllegalArgumentException.class, () -> room.setRoomCode(1000));
        assertThrows(IllegalArgumentException.class, () -> room.setRoomCode(200));

        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());
        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());
    }

    @Test
    public void roomSetTypeRejectsUnknownType() {
        Room room = new Room();
        assertThrows(IllegalArgumentException.class, () -> room.setType("Suite"));
        assertThrows(IllegalArgumentException.class, () -> room.setType(null));

        room.setType(RoomType.ADVANCED);
        assertEquals(RoomType.ADVANCED, room.getType());
        room.setType(RoomType.DELUXE);
        assertEquals(RoomType.DELUXE, room.getType());
    }

    @Test
    public void roomSetCapacityRejectsOutOfRange() {
        Room room = new Room();
        assertThrows(IllegalArgumentException.class, () -> room.setCapacity(0));
        assertThrows(IllegalArgumentException.class, () -> room.setCapacity(11));

        room.setCapacity(1);
        assertEquals(1, room.getCapacity());
        room.setCapacity(10);
        assertEquals(10, room.getCapacity());
    }

    @Test
    public void roomSetPriceRejectsIllegalValues() {
        Room room = new Room();
        assertThrows(IllegalArgumentException.class, () -> room.setPrice(0));
        assertThrows(IllegalArgumentException.class, () -> room.setPrice(-1));
        assertThrows(IllegalArgumentException.class, () -> room.setPrice(100.123));

        room.setPrice(0.01);
        assertEquals(0.01, room.getPrice(), 1e-9);
        room.setPrice(100.12);
        assertEquals(100.12, room.getPrice(), 1e-9);
    }

    @Test
    public void roomBookFromFreeStateChangesToBookedAndPrints() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        String out = capture(() -> room.book());
        assertEquals("Operation: Book Room" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof BookedState);
    }

    @Test
    public void roomUnsubscribeFromBookedStateChangesToFreeAndPrints() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new BookedState());

        String out = capture(() -> room.unsubscribe());
        assertEquals("Operation: Unsubscribe" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void roomCheckInFromFreeStateChangesToCheckInAndPrints() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        String out = capture(() -> room.checkIn());
        assertEquals("Operation: Check In" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void roomCheckInFromBookedStateChangesToCheckInAndPrints() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new BookedState());

        String out = capture(() -> room.checkIn());
        assertEquals("Operation: Check In" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void roomCheckOutFromCheckInStateChangesToFreeAndPrints() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new CheckInState());

        String out = capture(() -> room.checkOut());
        assertEquals("Operation: Check Out" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void roomIllegalTransitionsThrow() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);

        assertThrows(IllegalStateException.class, () -> room.unsubscribe());
        assertThrows(IllegalStateException.class, () -> room.checkOut());

        room.setState(new BookedState());
        assertThrows(IllegalStateException.class, () -> room.book());
        assertThrows(IllegalStateException.class, () -> room.checkOut());

        room.setState(new CheckInState());
        assertThrows(IllegalStateException.class, () -> room.book());
        assertThrows(IllegalStateException.class, () -> room.unsubscribe());
        assertThrows(IllegalStateException.class, () -> room.checkIn());
    }

    @Test
    public void roomToStringContainsAllFields() {
        Room room = new Room(101, RoomType.ADVANCED, 3, 150.0);
        String expected = "RoomCode: 101" + SEP
                + "RoomType: Advanced Room" + SEP
                + "Capacity: 3" + SEP
                + "RoomState: Free" + SEP
                + "Price: 150.0" + SEP;
        assertEquals(expected, room.toString());
    }

    @Test
    public void hotelConstructorResetsStaticRooms() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        assertEquals(1, Hotel.rooms.size());

        new Hotel();

        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void queryRoomFindsExistingRoomAndPrints() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        Room room = findRoom(101);

        String out = capture(() -> Hotel.queryRoom(101));
        assertEquals(room.toString(), out);
    }

    @Test
    public void queryRoomMissingRoomThrows() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> Hotel.queryRoom(999));
        assertEquals("Room not exist: 999", ex.getMessage());
    }

    @Test
    public void addRoomComputesPriceByTypeAndCapacity() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.ADVANCED, 102, 3);
        Hotel.addRoom(RoomType.DELUXE, 103, 4);

        assertEquals(3, Hotel.rooms.size());

        Room standard = findRoom(101);
        Room advanced = findRoom(102);
        Room deluxe = findRoom(103);

        assertEquals(100.0, standard.getPrice(), 1e-9);
        assertEquals(210.0, advanced.getPrice(), 1e-9);
        assertEquals(320.0, deluxe.getPrice(), 1e-9);

        assertEquals(RoomType.STANDARD, standard.getType());
        assertEquals(RoomType.ADVANCED, advanced.getType());
        assertEquals(RoomType.DELUXE, deluxe.getType());
        assertEquals(3, advanced.getCapacity());
        assertTrue(standard.getState() instanceof FreeTimeState);
    }

    @Test
    public void addRoomRejectsDuplicateRoomCode() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.DELUXE, 101, 2));
        assertEquals("Room Exist:101", ex.getMessage());
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void addRoomRejectsInvalidType() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> Hotel.addRoom("Suite", 101, 1));
        assertEquals("Type not exists: Suite", ex.getMessage());
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void addRoomRejectsInvalidCapacity() {
        IllegalArgumentException ex0 = assertThrows(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 101, 0));
        assertEquals("Capacity should between 0~10.", ex0.getMessage());

        IllegalArgumentException ex11 = assertThrows(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 102, 11));
        assertEquals("Capacity should between 0~10.", ex11.getMessage());

        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void addRoomRejectsInvalidRoomCode() {
        IllegalArgumentException ex100 = assertThrows(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 100, 1));
        assertEquals("Illegal RoomCode: 100", ex100.getMessage());

        IllegalArgumentException ex1000 = assertThrows(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 1000, 1));
        assertEquals("Illegal RoomCode: 1000", ex1000.getMessage());

        IllegalArgumentException ex200 = assertThrows(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 200, 1));
        assertEquals("Illegal RoomCode: 200", ex200.getMessage());

        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void printAllRoomsInfoSortsByStateTypePriceAndCode() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.ADVANCED, 102, 2);
        Hotel.addRoom(RoomType.DELUXE, 103, 2);
        Hotel.addRoom(RoomType.STANDARD, 104, 3);
        Hotel.addRoom(RoomType.STANDARD, 105, 1);
        Hotel.addRoom(RoomType.STANDARD, 106, 2);

        String bookOut = capture(() -> findRoom(101).book());
        assertTrue(bookOut.contains("Operation: Book Room"));

        String checkInOut = capture(() -> findRoom(104).checkIn());
        assertTrue(checkInOut.contains("Operation: Check In"));

        String out = capture(Hotel::printAllRoomsInfo);

        assertBefore(out, "RoomCode: 102", "RoomCode: 103");
        assertBefore(out, "RoomCode: 103", "RoomCode: 106");
        assertBefore(out, "RoomCode: 106", "RoomCode: 105");
        assertBefore(out, "RoomCode: 105", "RoomCode: 104");
        assertBefore(out, "RoomCode: 104", "RoomCode: 101");
    }

    @Test
    public void getFreeRoomsFiltersAndSorts() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.ADVANCED, 102, 2);
        Hotel.addRoom(RoomType.DELUXE, 103, 2);
        Hotel.addRoom(RoomType.DELUXE, 104, 3);
        Hotel.addRoom(RoomType.STANDARD, 105, 2);
        Hotel.addRoom(RoomType.STANDARD, 106, 2);

        String bookOut = capture(() -> findRoom(101).book());
        assertTrue(bookOut.contains("Operation: Book Room"));

        List<Room> freeRooms = Hotel.getFreeRooms();

        assertEquals(5, freeRooms.size());
        assertEquals(104, freeRooms.get(0).getRoomCode());
        assertEquals(103, freeRooms.get(1).getRoomCode());
        assertEquals(102, freeRooms.get(2).getRoomCode());
        assertEquals(106, freeRooms.get(3).getRoomCode());
        assertEquals(105, freeRooms.get(4).getRoomCode());

        for (Room room : freeRooms) {
            assertTrue(room.getState() instanceof FreeTimeState);
        }
    }

    @Test
    public void getFreeRoomsReturnsEmptyListWhenNoFreeRoomExists() {
        assertTrue(Hotel.getFreeRooms().isEmpty());

        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        capture(() -> findRoom(101).book());

        assertTrue(Hotel.getFreeRooms().isEmpty());
    }

    @Test
    public void removeRoomFromListRemovesExistingRoom() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);

        Hotel.removeRoomFromList(101);

        assertTrue(Hotel.rooms.isEmpty());
        assertThrows(IllegalArgumentException.class, () -> Hotel.queryRoom(101));
    }

    @Test
    public void removeRoomFromListMissingRoomThrows() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> Hotel.removeRoomFromList(999));
        assertEquals("Room not Exist:999", ex.getMessage());
    }

    @Test
    public void managerCheckInMissingRoomThrowsNpe() {
        Manager manager = new Manager();
        NullPointerException ex = assertThrows(NullPointerException.class,
                () -> manager.checkIn(1, 999));
        assertEquals("Room not exists: 999", ex.getMessage());
    }

    @Test
    public void managerCheckInAppliesDiscounts() {
        Manager manager = new Manager();
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.STANDARD, 102, 1);
        Hotel.addRoom(RoomType.STANDARD, 103, 1);
        Hotel.addRoom(RoomType.ADVANCED, 104, 2);

        assertEquals(640.0, checkInWithCapture(manager, 8, 101), 1e-6);
        assertEquals(630.0, checkInWithCapture(manager, 7, 102), 1e-6);
        assertEquals(360.0, checkInWithCapture(manager, 4, 103), 1e-6);
        assertEquals(180.0, checkInWithCapture(manager, 1, 104), 1e-6);

        assertTrue(findRoom(101).getState() instanceof CheckInState);
        assertTrue(findRoom(102).getState() instanceof CheckInState);
        assertTrue(findRoom(103).getState() instanceof CheckInState);
        assertTrue(findRoom(104).getState() instanceof CheckInState);
    }

    @Test
    public void managerCheckInRejectsNonPositiveDays() {
        Manager manager = new Manager();
        Hotel.addRoom(RoomType.STANDARD, 101, 1);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintStream old = System.out;
        try {
            System.setOut(new PrintStream(out));
            try {
                manager.checkIn(0, 101);
                fail("Expected IllegalArgumentException");
            } catch (IllegalArgumentException e) {
                assertEquals("Days should larger than zero.", e.getMessage());
            }
        } finally {
            System.setOut(old);
        }

        assertTrue(out.toString().contains("Operation: Check In"));
        assertTrue(findRoom(101).getState() instanceof CheckInState);
    }

    @Test
    public void managerCheckInRejectsAlreadyCheckedInRoom() {
        Manager manager = new Manager();
        Hotel.addRoom(RoomType.STANDARD, 101, 1);

        String out = capture(() -> manager.checkIn(1, 101));
        assertTrue(out.contains("Operation: Check In"));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> manager.checkIn(1, 101));
        assertTrue(ex.getMessage().contains("Cannot check in under current state"));
    }

    @Test
    public void managerTransferPriceConvertsNumbersToRoman() {
        Manager manager = new Manager();

        assertEquals("I", manager.transferPrice(1));
        assertEquals("IV", manager.transferPrice(4));
        assertEquals("IX", manager.transferPrice(9));
        assertEquals("XL", manager.transferPrice(40));
        assertEquals("XC", manager.transferPrice(90));
        assertEquals("CD", manager.transferPrice(400));
        assertEquals("CM", manager.transferPrice(900));
        assertEquals("M", manager.transferPrice(1000));
        assertEquals("MMXXIV", manager.transferPrice(2024));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999));
        assertEquals("", manager.transferPrice(0));
    }

    @Test
    public void managerTransferPriceHandlesRoundingAndRange() {
        Manager manager = new Manager();

        assertEquals("II", manager.transferPrice(1.5));
        assertEquals("I", manager.transferPrice(1.4));
        assertEquals("III", manager.transferPrice(2.5));
        assertEquals("", manager.transferPrice(-0.4));

        assertNull(manager.transferPrice(-0.6));
        assertNull(manager.transferPrice(-1));
        assertNull(manager.transferPrice(4000));
        assertNull(manager.transferPrice(3999.6));
    }
}

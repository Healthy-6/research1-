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

    /* ==================== helpers ==================== */

    private String capture(Runnable action) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(out));
            action.run();
        } finally {
            System.setOut(original);
        }
        return out.toString();
    }

    private static void expectException(Class<? extends Throwable> expected, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return;
            }
            throw new AssertionError("Expected " + expected.getName()
                    + " but got " + t.getClass().getName() + ": " + t.getMessage(), t);
        }
        fail("Expected exception " + expected.getName() + " but nothing was thrown");
    }

    private static Room roomWithCode(int code) {
        for (Room r : Hotel.rooms) {
            if (r.getRoomCode() == code) {
                return r;
            }
        }
        return null;
    }

    private static Room newFreeRoom() {
        return new Room(101, RoomType.STANDARD, 2, 200.0);
    }

    /* ==================== Room ==================== */

    @Test
    public void defaultRoomIsFreeAndEmpty() {
        Room room = new Room();
        assertTrue(room.getState() instanceof FreeTimeState);
        assertEquals("RoomState: Free", room.getState().toString());
        assertEquals(0, room.getRoomCode());
        assertNull(room.getType());
        assertEquals(0, room.getCapacity());
        assertEquals(0.0, room.getPrice(), 1e-9);
    }

    @Test
    public void constructorSetsAllProperties() {
        Room room = new Room(101, RoomType.STANDARD, 2, 200.5);
        assertEquals(101, room.getRoomCode());
        assertEquals("Standard Room", room.getType());
        assertEquals(2, room.getCapacity());
        assertEquals(200.5, room.getPrice(), 1e-9);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void toStringFormatsAllFields() {
        Room room = new Room(101, RoomType.STANDARD, 2, 200.5);
        String expected = "RoomCode: 101" + SEP
                + "RoomType: Standard Room" + SEP
                + "Capacity: 2" + SEP
                + "RoomState: Free" + SEP
                + "Price: 200.5" + SEP;
        assertEquals(expected, room.toString());
    }

    @Test
    public void setRoomCodeAcceptsLegalValues() {
        Room room = new Room();
        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());
        room.setRoomCode(909);
        assertEquals(909, room.getRoomCode());
        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());
    }

    @Test
    public void setRoomCodeRejectsIllegalValues() {
        final Room room = new Room();
        int[] illegal = {100, 0, -1, 1000, 200, 300, 401, 1001};
        for (final int code : illegal) {
            expectException(IllegalArgumentException.class, () -> room.setRoomCode(code));
        }
    }

    @Test
    public void setTypeRejectsUnknownTypes() {
        final Room room = new Room();
        expectException(IllegalArgumentException.class, () -> room.setType("Luxury Room"));
        expectException(IllegalArgumentException.class, () -> room.setType(null));
        room.setType(RoomType.ADVANCED);
        assertEquals("Advanced Room", room.getType());
        room.setType(RoomType.DELUXE);
        assertEquals("Deluxe Room", room.getType());
    }

    @Test
    public void setCapacityValidatesRange() {
        final Room room = new Room();
        expectException(IllegalArgumentException.class, () -> room.setCapacity(0));
        expectException(IllegalArgumentException.class, () -> room.setCapacity(-3));
        expectException(IllegalArgumentException.class, () -> room.setCapacity(11));
        room.setCapacity(1);
        assertEquals(1, room.getCapacity());
        room.setCapacity(10);
        assertEquals(10, room.getCapacity());
    }

    @Test
    public void setPriceValidatesValue() {
        final Room room = new Room();
        expectException(IllegalArgumentException.class, () -> room.setPrice(0));
        expectException(IllegalArgumentException.class, () -> room.setPrice(-1.5));
        expectException(IllegalArgumentException.class, () -> room.setPrice(1.234));
        room.setPrice(1.23);
        assertEquals(1.23, room.getPrice(), 1e-9);
        room.setPrice(100);
        assertEquals(100.0, room.getPrice(), 1e-9);
    }

    @Test
    public void setStateChangesState() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100);
        room.setState(new CheckInState());
        assertTrue(room.getState() instanceof CheckInState);
        assertTrue(room.toString().contains("RoomState: CheckIn"));
        room.setState(new BookedState());
        assertTrue(room.toString().contains("RoomState: Booked"));
    }

    @Test
    public void bookFromFreeStatePrintsAndChangesState() {
        final Room room = newFreeRoom();
        String out = capture(() -> room.book());
        assertEquals("Operation: Book Room" + SEP + "Room: 101" + SEP + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof BookedState);
        assertEquals("RoomState: Booked", room.getState().toString());
    }

    @Test
    public void checkInFromFreeStatePrintsAndChangesState() {
        final Room room = newFreeRoom();
        String out = capture(() -> room.checkIn());
        assertEquals("Operation: Check In" + SEP + "Room: 101" + SEP + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof CheckInState);
        assertEquals("RoomState: CheckIn", room.getState().toString());
    }

    @Test
    public void unsubscribeFromFreeStateThrows() {
        final Room room = newFreeRoom();
        expectException(IllegalStateException.class, () -> room.unsubscribe());
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void checkOutFromFreeStateThrows() {
        final Room room = newFreeRoom();
        try {
            room.checkOut();
            fail("expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().contains("RoomState: Free"));
        }
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void bookedRoomCanBeUnsubscribed() {
        final Room room = newFreeRoom();
        capture(() -> room.book());
        String out = capture(() -> room.unsubscribe());
        assertEquals("Operation: Unsubscribe" + SEP + "Room: 101" + SEP + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void bookedRoomCanCheckIn() {
        final Room room = newFreeRoom();
        capture(() -> room.book());
        String out = capture(() -> room.checkIn());
        assertEquals("Operation: Check In" + SEP + "Room: 101" + SEP + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void bookedRoomCannotBeBookedOrCheckedOut() {
        final Room room = newFreeRoom();
        capture(() -> room.book());
        expectException(IllegalStateException.class, () -> room.book());
        expectException(IllegalStateException.class, () -> room.checkOut());
        assertTrue(room.getState() instanceof BookedState);
    }

    @Test
    public void checkedInRoomCanCheckOut() {
        final Room room = newFreeRoom();
        capture(() -> room.checkIn());
        String out = capture(() -> room.checkOut());
        assertEquals("Operation: Check Out" + SEP + "Room: 101" + SEP + "Result: Success" + SEP, out);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void checkedInRoomRejectsOtherOperations() {
        final Room room = newFreeRoom();
        capture(() -> room.checkIn());
        expectException(IllegalStateException.class, () -> room.book());
        expectException(IllegalStateException.class, () -> room.unsubscribe());
        expectException(IllegalStateException.class, () -> room.checkIn());
        assertTrue(room.getState() instanceof CheckInState);
    }

    /* ==================== Hotel ==================== */

    @Test
    public void queryRoomPrintsRoomInfo() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        Room expected = roomWithCode(101);
        String out = capture(() -> Hotel.queryRoom(101));
        assertEquals(expected.toString(), out);
    }

    @Test
    public void queryMissingRoomThrows() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        try {
            Hotel.queryRoom(102);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("102"));
        }
    }

    @Test
    public void printAllRoomsInfoWithNoRoomsPrintsNothing() {
        assertEquals("", capture(() -> Hotel.printAllRoomsInfo()));
    }

    @Test
    public void printAllRoomsInfoSortsByTypeThenPriceThenCode() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);   // 100
        Hotel.addRoom(RoomType.STANDARD, 102, 1);   // 100
        Hotel.addRoom(RoomType.STANDARD, 103, 1);
        roomWithCode(103).setPrice(500);
        Hotel.addRoom(RoomType.ADVANCED, 104, 1);   // 150

        String out = capture(() -> Hotel.printAllRoomsInfo());

        int i104 = out.indexOf("RoomCode: 104");
        int i103 = out.indexOf("RoomCode: 103");
        int i102 = out.indexOf("RoomCode: 102");
        int i101 = out.indexOf("RoomCode: 101");
        assertTrue(i104 >= 0);
        assertTrue(i103 > i104);
        assertTrue(i102 > i103);
        assertTrue(i101 > i102);
        assertTrue(out.contains("RoomType: Advanced Room"));
        assertTrue(out.contains("RoomState: Free"));
    }

    @Test
    public void printAllRoomsInfoSortsByState() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.STANDARD, 102, 1);
        Hotel.addRoom(RoomType.STANDARD, 103, 1);
        capture(() -> roomWithCode(101).checkIn());
        capture(() -> roomWithCode(102).book());

        String out = capture(() -> Hotel.printAllRoomsInfo());

        int free = out.indexOf("RoomState: Free");
        int checkIn = out.indexOf("RoomState: CheckIn");
        int booked = out.indexOf("RoomState: Booked");
        assertTrue(free >= 0);
        assertTrue(checkIn > free);
        assertTrue(booked > checkIn);
        assertTrue(out.indexOf("RoomCode: 103") < out.indexOf("RoomCode: 101"));
        assertTrue(out.indexOf("RoomCode: 101") < out.indexOf("RoomCode: 102"));
    }

    @Test
    public void getFreeRoomsReturnsOnlyFreeRoomsSorted() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        roomWithCode(101).setPrice(300);
        Hotel.addRoom(RoomType.STANDARD, 102, 1);
        roomWithCode(102).setPrice(500);
        Hotel.addRoom(RoomType.ADVANCED, 103, 1);
        Hotel.addRoom(RoomType.DELUXE, 104, 1);
        Hotel.addRoom(RoomType.DELUXE, 105, 1);
        capture(() -> roomWithCode(105).book());

        List<Room> free = Hotel.getFreeRooms();

        assertEquals(4, free.size());
        assertEquals(104, free.get(0).getRoomCode());
        assertEquals(103, free.get(1).getRoomCode());
        assertEquals(102, free.get(2).getRoomCode());
        assertEquals(101, free.get(3).getRoomCode());
    }

    @Test
    public void getFreeRoomsReturnsEmptyListWhenNoRooms() {
        List<Room> free = Hotel.getFreeRooms();
        assertNotNull(free);
        assertTrue(free.isEmpty());
    }

    @Test
    public void addRoomComputesPriceFromTypeAndCapacity() {
        Hotel.addRoom(RoomType.STANDARD, 101, 3);
        Room standard = roomWithCode(101);
        assertNotNull(standard);
        assertEquals("Standard Room", standard.getType());
        assertEquals(3, standard.getCapacity());
        assertEquals(140.0, standard.getPrice(), 1e-9);
        assertTrue(standard.getState() instanceof FreeTimeState);

        Hotel.addRoom(RoomType.ADVANCED, 102, 2);
        assertEquals(180.0, roomWithCode(102).getPrice(), 1e-9);

        Hotel.addRoom(RoomType.DELUXE, 103, 4);
        assertEquals(320.0, roomWithCode(103).getPrice(), 1e-9);

        assertEquals(3, Hotel.rooms.size());
    }

    @Test
    public void addRoomRejectsDuplicateCode() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        try {
            Hotel.addRoom(RoomType.DELUXE, 101, 2);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("101"));
        }
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void addRoomRejectsIllegalType() {
        expectException(IllegalArgumentException.class, () -> Hotel.addRoom("Luxury Room", 101, 1));
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void addRoomRejectsIllegalCapacity() {
        expectException(IllegalArgumentException.class, () -> Hotel.addRoom(RoomType.STANDARD, 101, 0));
        expectException(IllegalArgumentException.class, () -> Hotel.addRoom(RoomType.STANDARD, 102, 11));
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void addRoomRejectsIllegalRoomCode() {
        expectException(IllegalArgumentException.class, () -> Hotel.addRoom(RoomType.STANDARD, 100, 1));
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void removeRoomFromListRemovesRoom() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.STANDARD, 102, 1);

        Hotel.removeRoomFromList(101);

        assertEquals(1, Hotel.rooms.size());
        assertNull(roomWithCode(101));
        assertNotNull(roomWithCode(102));
    }

    @Test
    public void removeMissingRoomThrows() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        try {
            Hotel.removeRoomFromList(102);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("102"));
        }
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void mainPrintsIntegerMaxValue() {
        String out = capture(() -> Hotel.main(new String[0]));
        assertTrue(out.contains(String.valueOf(Integer.MAX_VALUE)));
    }

    /* ==================== Manager ==================== */

    @Test
    public void checkInThrowsWhenRoomDoesNotExist() {
        Manager manager = new Manager();
        try {
            manager.checkIn(3, 101);
            fail("expected NullPointerException");
        } catch (NullPointerException e) {
            assertTrue(e.getMessage().contains("101"));
        }
    }

    @Test
    public void checkInAppliesDiscountsByDays() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1); // price 100
        Hotel.addRoom(RoomType.STANDARD, 102, 1);
        Hotel.addRoom(RoomType.STANDARD, 103, 1);
        Hotel.addRoom(RoomType.STANDARD, 104, 1);
        Manager manager = new Manager();

        assertEquals(300.0, manager.checkIn(3, 101), 1e-9);
        assertTrue(roomWithCode(101).getState() instanceof CheckInState);

        assertEquals(360.0, manager.checkIn(4, 102), 1e-9);
        assertEquals(630.0, manager.checkIn(7, 103), 1e-9);
        assertEquals(640.0, manager.checkIn(8, 104), 1e-9);
    }

    @Test
    public void checkInRejectsNonPositiveDays() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        final Manager manager = new Manager();
        expectException(IllegalArgumentException.class, () -> manager.checkIn(0, 101));
        expectException(IllegalArgumentException.class, () -> manager.checkIn(-2, 101));
    }

    @Test
    public void checkInTwiceOnSameRoomThrows() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        final Manager manager = new Manager();
        manager.checkIn(2, 101);
        expectException(IllegalStateException.class, () -> manager.checkIn(2, 101));
    }

    @Test
    public void transferPriceConvertsToRoman() {
        Manager manager = new Manager();
        assertEquals("MCMXCIV", manager.transferPrice(1994));
        assertEquals("MMXX", manager.transferPrice(2020.0));
        assertEquals("I", manager.transferPrice(1.4));
        assertEquals("III", manager.transferPrice(2.5));
        assertEquals("M", manager.transferPrice(999.6));
        assertEquals("CXL", manager.transferPrice(140));
        assertEquals("", manager.transferPrice(0));
    }

    @Test
    public void transferPriceReturnsNullOutOfRange() {
        Manager manager = new Manager();
        assertNull(manager.transferPrice(4000));
        assertNull(manager.transferPrice(-1));
    }
}

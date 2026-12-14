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

    private String captureOutput(Runnable action) {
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

    private void assertException(Class<? extends Throwable> expectedType,
                                 String expectedMessage,
                                 Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            assertTrue("Unexpected exception type: " + t.getClass().getName(),
                    expectedType.isInstance(t));
            assertEquals(expectedMessage, t.getMessage());
            return;
        }
        fail("Expected exception: " + expectedType.getName());
    }

    private Room getRoom(int roomCode) {
        for (Room room : Hotel.rooms) {
            if (room.getRoomCode() == roomCode) {
                return room;
            }
        }
        fail("Room not found: " + roomCode);
        return null;
    }

    @Test
    public void defaultRoomHasFreeState() {
        Room room = new Room();
        assertTrue(room.getState() instanceof FreeTimeState);
        assertEquals(0, room.getRoomCode());
        assertNull(room.getType());
        assertEquals(0, room.getCapacity());
        assertEquals(0.0, room.getPrice(), 0.0001);
    }

    @Test
    public void roomConstructorAndToString() {
        Room room = new Room(101, RoomType.STANDARD, 2, 120.0);

        assertEquals(101, room.getRoomCode());
        assertEquals(RoomType.STANDARD, room.getType());
        assertEquals(2, room.getCapacity());
        assertEquals(120.0, room.getPrice(), 0.0001);
        assertEquals("RoomState: Free", room.getState().toString());

        String expected = "RoomCode: 101" + SEP
                + "RoomType: Standard Room" + SEP
                + "Capacity: 2" + SEP
                + "RoomState: Free" + SEP
                + "Price: 120.0" + SEP;

        assertEquals(expected, room.toString());
    }

    @Test
    public void roomCodeValidation() {
        assertException(IllegalArgumentException.class, "Illegal RoomCode: 100",
                () -> new Room(100, RoomType.STANDARD, 1, 100.0));
        assertException(IllegalArgumentException.class, "Illegal RoomCode: 1000",
                () -> new Room(1000, RoomType.STANDARD, 1, 100.0));
        assertException(IllegalArgumentException.class, "Illegal RoomCode: 200",
                () -> new Room(200, RoomType.STANDARD, 1, 100.0));

        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        assertEquals(101, room.getRoomCode());
    }

    @Test
    public void roomTypeValidation() {
        assertException(IllegalArgumentException.class, "Type not exists: Suite",
                () -> new Room(101, "Suite", 1, 100.0));
        assertException(IllegalArgumentException.class, "Type not exists: null",
                () -> new Room(101, null, 1, 100.0));
    }

    @Test
    public void capacityValidation() {
        assertException(IllegalArgumentException.class, "Capacity should between 0~10.",
                () -> new Room(101, RoomType.STANDARD, 0, 100.0));
        assertException(IllegalArgumentException.class, "Capacity should between 0~10.",
                () -> new Room(101, RoomType.STANDARD, 11, 100.0));

        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setCapacity(10);
        assertEquals(10, room.getCapacity());
    }

    @Test
    public void priceValidation() {
        assertException(IllegalArgumentException.class, "Price cannot less than zero: 0.0",
                () -> new Room(101, RoomType.STANDARD, 1, 0.0));
        assertException(IllegalArgumentException.class, "Price cannot less than zero: -1.0",
                () -> new Room(101, RoomType.STANDARD, 1, -1.0));
        assertException(IllegalArgumentException.class, "Price length is wrong: 10.123",
                () -> new Room(101, RoomType.STANDARD, 1, 10.123));

        Room room = new Room(101, RoomType.STANDARD, 1, 10.12);
        assertEquals(10.12, room.getPrice(), 0.0001);
        room.setPrice(100.0);
        assertEquals(100.0, room.getPrice(), 0.0001);
    }

    @Test
    public void freeRoomBookTransition() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        String output = captureOutput(room::book);

        assertEquals("Operation: Book Room" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, output);
        assertTrue(room.getState() instanceof BookedState);
    }

    @Test
    public void freeRoomCheckInTransition() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        String output = captureOutput(room::checkIn);

        assertEquals("Operation: Check In" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, output);
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void bookedRoomUnsubscribeTransition() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new BookedState());
        String output = captureOutput(room::unsubscribe);

        assertEquals("Operation: Unsubscribe" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, output);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void bookedRoomCheckInTransition() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new BookedState());
        String output = captureOutput(room::checkIn);

        assertEquals("Operation: Check In" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, output);
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void checkInRoomCheckOutTransition() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new CheckInState());
        String output = captureOutput(room::checkOut);

        assertEquals("Operation: Check Out" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, output);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void freeRoomInvalidTransitions() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);

        assertException(IllegalStateException.class,
                "Cannot unsubscribe under current state, RoomState: Free",
                room::unsubscribe);
        assertException(IllegalStateException.class,
                "Cannot check out under current state, RoomState: Free",
                room::checkOut);
    }

    @Test
    public void bookedRoomInvalidTransitions() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new BookedState());

        assertException(IllegalStateException.class,
                "Cannot book under current state, RoomState: Booked",
                room::book);
        assertException(IllegalStateException.class,
                "Cannot check out under current state, RoomState: Booked",
                room::checkOut);
    }

    @Test
    public void checkInRoomInvalidTransitions() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new CheckInState());

        assertException(IllegalStateException.class,
                "Cannot book under current state, RoomState: CheckIn",
                room::book);
        assertException(IllegalStateException.class,
                "Cannot unsubscribe under current state, RoomState: CheckIn",
                room::unsubscribe);
        assertException(IllegalStateException.class,
                "Cannot check in under current state, RoomState: CheckIn",
                room::checkIn);
    }

    @Test
    public void queryExistingRoomPrintsInfo() {
        Room room = new Room(321, RoomType.ADVANCED, 3, 210.0);
        Hotel.rooms.add(room);

        String output = captureOutput(() -> Hotel.queryRoom(321));
        assertEquals(room.toString(), output);
    }

    @Test
    public void queryMissingRoomThrows() {
        assertException(IllegalArgumentException.class, "Room not exist: 999",
                () -> Hotel.queryRoom(999));
    }

    @Test
    public void addRoomComputesPriceAndAdds() {
        Hotel.addRoom(RoomType.STANDARD, 401, 1);
        Hotel.addRoom(RoomType.ADVANCED, 402, 2);
        Hotel.addRoom(RoomType.DELUXE, 403, 3);
        Hotel.addRoom(RoomType.DELUXE, 404, 4);

        assertEquals(4, Hotel.rooms.size());
        assertEquals(100.0, getRoom(401).getPrice(), 0.0001);
        assertEquals(180.0, getRoom(402).getPrice(), 0.0001);
        assertEquals(280.0, getRoom(403).getPrice(), 0.0001);
        assertEquals(320.0, getRoom(404).getPrice(), 0.0001);

        assertEquals(RoomType.STANDARD, getRoom(401).getType());
        assertEquals(1, getRoom(401).getCapacity());
    }

    @Test
    public void addRoomRejectsDuplicateCode() {
        Hotel.addRoom(RoomType.STANDARD, 501, 1);

        assertException(IllegalArgumentException.class, "Room Exist:501",
                () -> Hotel.addRoom(RoomType.ADVANCED, 501, 2));
    }

    @Test
    public void addRoomRejectsInvalidType() {
        assertException(IllegalArgumentException.class, "Type not exists: Suite",
                () -> Hotel.addRoom("Suite", 502, 1));
    }

    @Test
    public void addRoomRejectsInvalidCapacity() {
        assertException(IllegalArgumentException.class, "Capacity should between 0~10.",
                () -> Hotel.addRoom(RoomType.STANDARD, 503, 0));
        assertException(IllegalArgumentException.class, "Capacity should between 0~10.",
                () -> Hotel.addRoom(RoomType.STANDARD, 504, 11));
    }

    @Test
    public void addRoomRejectsInvalidRoomCode() {
        assertException(IllegalArgumentException.class, "Illegal RoomCode: 100",
                () -> Hotel.addRoom(RoomType.STANDARD, 100, 1));
    }

    @Test
    public void removeRoomFromListRemovesFreeRoom() {
        Hotel.addRoom(RoomType.STANDARD, 601, 1);
        assertEquals(1, Hotel.rooms.size());

        Hotel.removeRoomFromList(601);
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void removeMissingRoomThrows() {
        assertException(IllegalArgumentException.class, "Room not Exist:602",
                () -> Hotel.removeRoomFromList(602));
    }

    @Test
    public void getFreeRoomsFiltersAndSorts() {
        Hotel.rooms.add(new Room(801, RoomType.STANDARD, 1, 100.0));
        Hotel.rooms.add(new Room(802, RoomType.DELUXE, 1, 300.0));
        Hotel.rooms.add(new Room(803, RoomType.ADVANCED, 1, 200.0));
        Hotel.rooms.add(new Room(804, RoomType.DELUXE, 1, 400.0));

        Room booked = new Room(805, RoomType.DELUXE, 1, 500.0);
        booked.setState(new BookedState());
        Hotel.rooms.add(booked);

        Room checkIn = new Room(806, RoomType.DELUXE, 1, 600.0);
        checkIn.setState(new CheckInState());
        Hotel.rooms.add(checkIn);

        List<Room> freeRooms = Hotel.getFreeRooms();

        assertEquals(4, freeRooms.size());
        assertEquals(804, freeRooms.get(0).getRoomCode());
        assertEquals(802, freeRooms.get(1).getRoomCode());
        assertEquals(803, freeRooms.get(2).getRoomCode());
        assertEquals(801, freeRooms.get(3).getRoomCode());
    }

    @Test
    public void printAllRoomsInfoSortsByStateTypePriceAndCode() {
        Room freeAdvancedHighCode = new Room(907, RoomType.ADVANCED, 1, 200.0);
        Room freeAdvancedLowCode = new Room(901, RoomType.ADVANCED, 1, 200.0);
        Room freeAdvancedLowPrice = new Room(908, RoomType.ADVANCED, 1, 100.0);
        Room freeDeluxe = new Room(902, RoomType.DELUXE, 1, 300.0);
        Room freeStandard = new Room(903, RoomType.STANDARD, 1, 100.0);

        Room checkInAdvanced = new Room(904, RoomType.ADVANCED, 1, 500.0);
        checkInAdvanced.setState(new CheckInState());

        Room checkInDeluxe = new Room(905, RoomType.DELUXE, 1, 600.0);
        checkInDeluxe.setState(new CheckInState());

        Room bookedStandard = new Room(906, RoomType.STANDARD, 1, 400.0);
        bookedStandard.setState(new BookedState());

        Hotel.rooms.add(freeStandard);
        Hotel.rooms.add(checkInDeluxe);
        Hotel.rooms.add(bookedStandard);
        Hotel.rooms.add(freeAdvancedLowPrice);
        Hotel.rooms.add(freeDeluxe);
        Hotel.rooms.add(freeAdvancedLowCode);
        Hotel.rooms.add(checkInAdvanced);
        Hotel.rooms.add(freeAdvancedHighCode);

        String output = captureOutput(Hotel::printAllRoomsInfo);
        String expected = freeAdvancedHighCode.toString()
                + freeAdvancedLowCode.toString()
                + freeAdvancedLowPrice.toString()
                + freeDeluxe.toString()
                + freeStandard.toString()
                + checkInAdvanced.toString()
                + checkInDeluxe.toString()
                + bookedStandard.toString();

        assertEquals(expected, output);
    }

    @Test
    public void managerCheckInWithoutDiscount() {
        Manager manager = new Manager();
        Hotel.rooms.add(new Room(701, RoomType.STANDARD, 1, 100.0));

        final double[] cost = new double[1];
        String output = captureOutput(() -> cost[0] = manager.checkIn(3, 701));

        assertEquals(300.0, cost[0], 0.0001);
        assertTrue(output.contains("Operation: Check In"));
        assertTrue(output.contains("Room: 701"));
        assertTrue(output.contains("Result: Success"));
        assertTrue(getRoom(701).getState() instanceof CheckInState);
    }

    @Test
    public void managerCheckInMidRangeDiscount() {
        Manager manager = new Manager();
        Hotel.rooms.add(new Room(702, RoomType.STANDARD, 1, 100.0));
        Hotel.rooms.add(new Room(703, RoomType.STANDARD, 1, 100.0));

        final double[] fourDaysCost = new double[1];
        String fourDaysOutput = captureOutput(() -> fourDaysCost[0] = manager.checkIn(4, 702));

        final double[] sevenDaysCost = new double[1];
        String sevenDaysOutput = captureOutput(() -> sevenDaysCost[0] = manager.checkIn(7, 703));

        assertEquals(360.0, fourDaysCost[0], 0.0001);
        assertEquals(630.0, sevenDaysCost[0], 0.0001);
        assertTrue(fourDaysOutput.contains("Room: 702"));
        assertTrue(sevenDaysOutput.contains("Room: 703"));
    }

    @Test
    public void managerCheckInLongStayDiscount() {
        Manager manager = new Manager();
        Hotel.rooms.add(new Room(704, RoomType.STANDARD, 1, 100.0));

        final double[] cost = new double[1];
        String output = captureOutput(() -> cost[0] = manager.checkIn(8, 704));

        assertEquals(640.0, cost[0], 0.0001);
        assertTrue(output.contains("Operation: Check In"));
        assertTrue(output.contains("Room: 704"));
    }

    @Test
    public void managerCheckInRejectsNonPositiveDays() {
        Manager manager = new Manager();
        Room room = new Room(705, RoomType.STANDARD, 1, 100.0);
        Hotel.rooms.add(room);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintStream old = System.out;
        try {
            System.setOut(new PrintStream(out));
            try {
                manager.checkIn(0, 705);
                fail("Expected IllegalArgumentException");
            } catch (IllegalArgumentException e) {
                assertEquals("Days should larger than zero.", e.getMessage());
            }
        } finally {
            System.setOut(old);
        }

        assertTrue(out.toString().contains("Operation: Check In"));
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void managerCheckInMissingRoomThrows() {
        assertException(NullPointerException.class, "Room not exists: 999",
                () -> new Manager().checkIn(1, 999));
    }

    @Test
    public void managerTransferPriceUsesRomanNumerals() {
        Manager manager = new Manager();

        assertEquals("I", manager.transferPrice(1.0));
        assertEquals("IV", manager.transferPrice(4.0));
        assertEquals("MCMXCIV", manager.transferPrice(1994.0));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999.0));
        assertEquals("II", manager.transferPrice(1.5));
        assertEquals("", manager.transferPrice(0.0));
    }

    @Test
    public void managerTransferPriceReturnsNullOutsideRange() {
        Manager manager = new Manager();

        assertNull(manager.transferPrice(-1.0));
        assertNull(manager.transferPrice(4000.0));
    }
}

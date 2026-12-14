package net.mooctest;

import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Arrays;

import static org.junit.Assert.*;

public class ExpTest {

    private static final String SEP = System.getProperty("line.separator");

    @Before
    public void setUp() {
        new Hotel();
    }

    private String captureOut(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream replacement = new PrintStream(bytes);
        try {
            System.setOut(replacement);
            action.run();
            replacement.flush();
            return bytes.toString();
        } finally {
            System.setOut(original);
            replacement.close();
        }
    }

    private <T extends Throwable> T expectException(Class<T> expected, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return expected.cast(t);
            }
            throw new AssertionError("Expected " + expected.getName()
                    + " but got " + t.getClass().getName(), t);
        }
        throw new AssertionError("Expected " + expected.getName()
                + " but no exception was thrown");
    }

    private String successOutput(String operation, int roomCode) {
        return "Operation: " + operation + SEP
                + "Room: " + roomCode + SEP
                + "Result: Success" + SEP;
    }

    private double managerCheckIn(Manager manager, int days, int roomCode) {
        double[] result = new double[1];
        String output = captureOut(() -> result[0] = manager.checkIn(days, roomCode));
        assertEquals(successOutput("Check In", roomCode), output);
        return result[0];
    }

    @Test
    public void testRoomConstructorAndToString() {
        Room room = new Room(101, RoomType.STANDARD, 2, 200.5);

        assertEquals(101, room.getRoomCode());
        assertEquals(RoomType.STANDARD, room.getType());
        assertEquals(2, room.getCapacity());
        assertEquals(200.5, room.getPrice(), 0.0);
        assertTrue(room.getState() instanceof FreeTimeState);

        String expected = "RoomCode: 101" + SEP
                + "RoomType: Standard Room" + SEP
                + "Capacity: 2" + SEP
                + "RoomState: Free" + SEP
                + "Price: 200.5" + SEP;
        assertEquals(expected, room.toString());
    }

    @Test
    public void testDefaultRoomStartsFree() {
        Room room = new Room();

        assertEquals(0, room.getRoomCode());
        assertNull(room.getType());
        assertEquals(0, room.getCapacity());
        assertEquals(0.0, room.getPrice(), 0.0);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testSetRoomCodeValidation() {
        Room room = new Room();

        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());

        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());

        int[] invalidCodes = {100, 1000, 200};
        for (int code : invalidCodes) {
            final int c = code;
            IllegalArgumentException e = expectException(
                    IllegalArgumentException.class, () -> room.setRoomCode(c));
            assertEquals("Illegal RoomCode: " + c, e.getMessage());
        }
    }

    @Test
    public void testSetTypeValidation() {
        Room room = new Room();

        room.setType(RoomType.STANDARD);
        assertEquals(RoomType.STANDARD, room.getType());

        room.setType(RoomType.ADVANCED);
        assertEquals(RoomType.ADVANCED, room.getType());

        room.setType(RoomType.DELUXE);
        assertEquals(RoomType.DELUXE, room.getType());

        IllegalArgumentException e = expectException(
                IllegalArgumentException.class, () -> room.setType("Suite"));
        assertEquals("Type not exists: Suite", e.getMessage());
    }

    @Test
    public void testSetCapacityValidation() {
        Room room = new Room();

        room.setCapacity(1);
        assertEquals(1, room.getCapacity());

        room.setCapacity(10);
        assertEquals(10, room.getCapacity());

        int[] invalidCapacities = {0, 11, -1};
        for (int capacity : invalidCapacities) {
            final int c = capacity;
            IllegalArgumentException e = expectException(
                    IllegalArgumentException.class, () -> room.setCapacity(c));
            assertEquals("Capacity should between 0~10.", e.getMessage());
        }
    }

    @Test
    public void testSetPriceValidation() {
        Room room = new Room();

        room.setPrice(0.01);
        assertEquals(0.01, room.getPrice(), 0.0);

        room.setPrice(999.99);
        assertEquals(999.99, room.getPrice(), 0.0);

        IllegalArgumentException e = expectException(
                IllegalArgumentException.class, () -> room.setPrice(0.0));
        assertEquals("Price cannot less than zero: 0.0", e.getMessage());

        e = expectException(IllegalArgumentException.class, () -> room.setPrice(1.234));
        assertEquals("Price length is wrong: 1.234", e.getMessage());

        expectException(IllegalArgumentException.class, () -> room.setPrice(-1.0));
    }

    @Test
    public void testFreeStateBook() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);

        String output = captureOut(room::book);

        assertEquals(successOutput("Book Room", 101), output);
        assertTrue(room.getState() instanceof BookedState);
    }

    @Test
    public void testFreeStateCheckIn() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);

        String output = captureOut(room::checkIn);

        assertEquals(successOutput("Check In", 101), output);
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void testFreeStateInvalidOperations() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);

        IllegalStateException e = expectException(
                IllegalStateException.class, room::unsubscribe);
        assertEquals("Cannot unsubscribe under current state, RoomState: Free",
                e.getMessage());

        e = expectException(IllegalStateException.class, room::checkOut);
        assertEquals("Cannot check out under current state, RoomState: Free",
                e.getMessage());

        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testBookedStateCheckIn() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new BookedState());

        String output = captureOut(room::checkIn);

        assertEquals(successOutput("Check In", 101), output);
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void testBookedStateUnsubscribe() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new BookedState());

        String output = captureOut(room::unsubscribe);

        assertEquals(successOutput("Unsubscribe", 101), output);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testBookedStateInvalidOperations() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new BookedState());

        IllegalStateException e = expectException(
                IllegalStateException.class, room::book);
        assertEquals("Cannot book under current state, RoomState: Booked",
                e.getMessage());

        e = expectException(IllegalStateException.class, room::checkOut);
        assertEquals("Cannot check out under current state, RoomState: Booked",
                e.getMessage());
    }

    @Test
    public void testCheckInStateCheckOut() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new CheckInState());

        String output = captureOut(room::checkOut);

        assertEquals(successOutput("Check Out", 101), output);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testCheckInStateInvalidOperations() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new CheckInState());

        IllegalStateException e = expectException(
                IllegalStateException.class, room::book);
        assertEquals("Cannot book under current state, RoomState: CheckIn",
                e.getMessage());

        e = expectException(IllegalStateException.class, room::unsubscribe);
        assertEquals("Cannot unsubscribe under current state, RoomState: CheckIn",
                e.getMessage());

        e = expectException(IllegalStateException.class, room::checkIn);
        assertEquals("Cannot check in under current state, RoomState: CheckIn",
                e.getMessage());
    }

    @Test
    public void testAddRoomCreatesCorrectPricesAndFields() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.ADVANCED, 102, 2);
        Hotel.addRoom(RoomType.DELUXE, 103, 4);

        assertEquals(3, Hotel.rooms.size());

        Room standard = Hotel.rooms.get(0);
        assertEquals(RoomType.STANDARD, standard.getType());
        assertEquals(1, standard.getCapacity());
        assertEquals(100.0, standard.getPrice(), 0.0001);

        Room advanced = Hotel.rooms.get(1);
        assertEquals(RoomType.ADVANCED, advanced.getType());
        assertEquals(2, advanced.getCapacity());
        assertEquals(180.0, advanced.getPrice(), 0.0001);

        Room deluxe = Hotel.rooms.get(2);
        assertEquals(RoomType.DELUXE, deluxe.getType());
        assertEquals(4, deluxe.getCapacity());
        assertEquals(320.0, deluxe.getPrice(), 0.0001);
    }

    @Test
    public void testAddRoomRejectsDuplicateCode() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);

        IllegalArgumentException e = expectException(
                IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.ADVANCED, 101, 2));

        assertEquals("Room Exist:101", e.getMessage());
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void testAddRoomRejectsInvalidType() {
        IllegalArgumentException e = expectException(
                IllegalArgumentException.class,
                () -> Hotel.addRoom("Suite", 101, 1));

        assertEquals("Type not exists: Suite", e.getMessage());
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomRejectsNullType() {
        expectException(IllegalArgumentException.class,
                () -> Hotel.addRoom(null, 101, 1));
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomRejectsInvalidCapacity() {
        expectException(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 101, 0));
        expectException(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 102, 11));
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomRejectsCapacityAboveFour() {
        expectException(IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 101, 5));
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testQueryRoom() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Room room = Hotel.rooms.get(0);

        String output = captureOut(() -> Hotel.queryRoom(101));
        assertEquals(room.toString(), output);

        IllegalArgumentException e = expectException(
                IllegalArgumentException.class, () -> Hotel.queryRoom(999));
        assertEquals("Room not exist: 999", e.getMessage());
    }

    @Test
    public void testRemoveFreeRoomFromList() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);

        Hotel.removeRoomFromList(101);
        assertTrue(Hotel.rooms.isEmpty());

        IllegalArgumentException e = expectException(
                IllegalArgumentException.class,
                () -> Hotel.removeRoomFromList(101));
        assertEquals("Room not Exist:101", e.getMessage());
    }

    @Test
    public void testRemoveRoomFromListRejectsNonFreeRoom() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Room room = Hotel.rooms.get(0);
        captureOut(room::book);

        expectException(IllegalArgumentException.class,
                () -> Hotel.removeRoomFromList(101));
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void testPrintAllRoomsInfoStateOrder() {
        Room free = new Room(101, RoomType.STANDARD, 1, 100.0);

        Room booked = new Room(102, RoomType.STANDARD, 1, 100.0);
        booked.setState(new BookedState());

        Room checkedIn = new Room(103, RoomType.STANDARD, 1, 100.0);
        checkedIn.setState(new CheckInState());

        Hotel.rooms.add(checkedIn);
        Hotel.rooms.add(booked);
        Hotel.rooms.add(free);

        String expected = free.toString() + booked.toString() + checkedIn.toString();
        String output = captureOut(Hotel::printAllRoomsInfo);
        assertEquals(expected, output);
    }

    @Test
    public void testPrintAllRoomsInfoTypeOrder() {
        Room standard = new Room(101, RoomType.STANDARD, 1, 100.0);
        Room deluxe = new Room(102, RoomType.DELUXE, 1, 100.0);
        Room advanced = new Room(103, RoomType.ADVANCED, 1, 100.0);

        Hotel.rooms.add(standard);
        Hotel.rooms.add(deluxe);
        Hotel.rooms.add(advanced);

        String expected = advanced.toString() + deluxe.toString() + standard.toString();
        String output = captureOut(Hotel::printAllRoomsInfo);
        assertEquals(expected, output);
    }

    @Test
    public void testPrintAllRoomsInfoPriceAndCodeOrder() {
        Room lowCode = new Room(101, RoomType.STANDARD, 1, 100.0);
        Room highCode = new Room(102, RoomType.STANDARD, 1, 100.0);
        Room highPrice = new Room(103, RoomType.STANDARD, 1, 200.0);

        Hotel.rooms.add(lowCode);
        Hotel.rooms.add(highPrice);
        Hotel.rooms.add(highCode);

        String expected = highPrice.toString() + highCode.toString() + lowCode.toString();
        String output = captureOut(Hotel::printAllRoomsInfo);
        assertEquals(expected, output);
    }

    @Test
    public void testPrintAllRoomsInfoPriceHasPriorityOverRoomCode() {
        Room expensive = new Room(101, RoomType.STANDARD, 1, 100.01);
        Room cheap = new Room(999, RoomType.STANDARD, 1, 100.00);

        Hotel.rooms.add(cheap);
        Hotel.rooms.add(expensive);

        String expected = expensive.toString() + cheap.toString();
        String output = captureOut(Hotel::printAllRoomsInfo);
        assertEquals(expected, output);
    }

    @Test
    public void testGetFreeRoomsFiltersAndSorts() {
        Room deluxeLow = new Room(101, RoomType.DELUXE, 1, 200.0);
        Room deluxeHigh = new Room(102, RoomType.DELUXE, 1, 500.0);
        Room advanced = new Room(103, RoomType.ADVANCED, 1, 300.0);
        Room standard = new Room(104, RoomType.STANDARD, 1, 400.0);

        Room booked = new Room(105, RoomType.DELUXE, 1, 900.0);
        booked.setState(new BookedState());

        Room checkedIn = new Room(106, RoomType.ADVANCED, 1, 800.0);
        checkedIn.setState(new CheckInState());

        Hotel.rooms.add(advanced);
        Hotel.rooms.add(booked);
        Hotel.rooms.add(deluxeLow);
        Hotel.rooms.add(standard);
        Hotel.rooms.add(checkedIn);
        Hotel.rooms.add(deluxeHigh);

        assertEquals(Arrays.asList(deluxeHigh, deluxeLow, advanced, standard),
                Hotel.getFreeRooms());
    }

    @Test
    public void testGetFreeRoomsPriceHasPriorityOverRoomCode() {
        Room expensive = new Room(101, RoomType.STANDARD, 1, 100.01);
        Room cheap = new Room(999, RoomType.STANDARD, 1, 100.00);

        Hotel.rooms.add(cheap);
        Hotel.rooms.add(expensive);

        assertEquals(Arrays.asList(expensive, cheap), Hotel.getFreeRooms());
    }

    @Test
    public void testManagerCheckInDiscounts() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.STANDARD, 102, 1);
        Hotel.addRoom(RoomType.STANDARD, 103, 1);
        Hotel.addRoom(RoomType.STANDARD, 104, 1);
        Manager manager = new Manager();

        assertEquals(640.0, managerCheckIn(manager, 8, 101), 0.0001);
        assertEquals(630.0, managerCheckIn(manager, 7, 102), 0.0001);
        assertEquals(360.0, managerCheckIn(manager, 4, 103), 0.0001);
        assertEquals(300.0, managerCheckIn(manager, 3, 104), 0.0001);

        for (Room room : Hotel.rooms) {
            assertTrue(room.getState() instanceof CheckInState);
        }
    }

    @Test
    public void testManagerCheckInMissingRoom() {
        Manager manager = new Manager();

        NullPointerException e = expectException(
                NullPointerException.class, () -> manager.checkIn(1, 999));
        assertEquals("Room not exists: 999", e.getMessage());
    }

    @Test
    public void testManagerCheckInRejectsNonPositiveDays() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Room room = Hotel.rooms.get(0);
        Manager manager = new Manager();

        IllegalArgumentException e = expectException(
                IllegalArgumentException.class,
                () -> captureOut(() -> manager.checkIn(0, 101)));
        assertEquals("Days should larger than zero.", e.getMessage());
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testTransferPriceRomanNumerals() {
        Manager manager = new Manager();

        assertEquals("I", manager.transferPrice(1.0));
        assertEquals("I", manager.transferPrice(1.4));
        assertEquals("II", manager.transferPrice(1.5));
        assertEquals("IV", manager.transferPrice(4.0));
        assertEquals("IX", manager.transferPrice(9.0));
        assertEquals("LVIII", manager.transferPrice(58.0));
        assertEquals("MCMXCIV", manager.transferPrice(1994.0));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999.0));
    }

    @Test
    public void testTransferPriceOutOfRomanRange() {
        Manager manager = new Manager();

        assertNull(manager.transferPrice(4000.0));
        assertNull(manager.transferPrice(-1.0));
    }
}

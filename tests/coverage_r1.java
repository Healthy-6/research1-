package net.mooctest;

import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static org.junit.Assert.*;

public class ExpTest {

    private static final String SEP = System.getProperty("line.separator");

    private Manager manager;

    @Before
    public void setUp() {
        new Hotel();
        manager = new Manager();
    }

    @Test
    public void testRoomConstructorsAndBasicAccessors() {
        Room defaultRoom = new Room();
        assertEquals(0, defaultRoom.getRoomCode());
        assertNull(defaultRoom.getType());
        assertEquals(0, defaultRoom.getCapacity());
        assertEquals(0.0, defaultRoom.getPrice(), 0.0001);
        assertTrue(defaultRoom.getState() instanceof FreeTimeState);

        Room room = new Room(101, RoomType.STANDARD, 2, 123.45);
        assertEquals(101, room.getRoomCode());
        assertEquals(RoomType.STANDARD, room.getType());
        assertEquals(2, room.getCapacity());
        assertEquals(123.45, room.getPrice(), 0.0001);
        assertTrue(room.getState() instanceof FreeTimeState);
        assertEquals("RoomCode: 101" + SEP
                + "RoomType: Standard Room" + SEP
                + "Capacity: 2" + SEP
                + "RoomState: Free" + SEP
                + "Price: 123.45" + SEP, room.toString());
    }

    @Test
    public void testSetRoomCodeValidation() {
        Room room = new Room();
        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());
        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());

        assertThrowsMessage("Illegal RoomCode: 1000", IllegalArgumentException.class,
                () -> room.setRoomCode(1000));
        assertThrowsMessage("Illegal RoomCode: 100", IllegalArgumentException.class,
                () -> room.setRoomCode(100));
        assertThrowsMessage("Illegal RoomCode: 200", IllegalArgumentException.class,
                () -> room.setRoomCode(200));
    }

    @Test
    public void testSetTypeValidationAndRoomType() {
        Room room = new Room();
        room.setType(RoomType.STANDARD);
        assertEquals(RoomType.STANDARD, room.getType());
        room.setType(RoomType.ADVANCED);
        assertEquals(RoomType.ADVANCED, room.getType());
        room.setType(RoomType.DELUXE);
        assertEquals(RoomType.DELUXE, room.getType());

        assertTrue(RoomType.isRoomType(RoomType.STANDARD));
        assertTrue(RoomType.isRoomType(RoomType.ADVANCED));
        assertTrue(RoomType.isRoomType(RoomType.DELUXE));
        assertFalse(RoomType.isRoomType("Suite"));

        assertThrowsMessage("Type not exists: Suite", IllegalArgumentException.class,
                () -> room.setType("Suite"));
    }

    @Test
    public void testSetCapacityValidation() {
        Room room = new Room();
        room.setCapacity(1);
        assertEquals(1, room.getCapacity());
        room.setCapacity(10);
        assertEquals(10, room.getCapacity());

        assertThrowsMessage("Capacity should between 0~10.", IllegalArgumentException.class,
                () -> room.setCapacity(0));
        assertThrowsMessage("Capacity should between 0~10.", IllegalArgumentException.class,
                () -> room.setCapacity(11));
    }

    @Test
    public void testSetPriceValidation() {
        Room room = new Room();
        room.setPrice(100.0);
        assertEquals(100.0, room.getPrice(), 0.0001);
        room.setPrice(1.23);
        assertEquals(1.23, room.getPrice(), 0.0001);

        assertThrowsMessage("Price cannot less than zero: 0.0", IllegalArgumentException.class,
                () -> room.setPrice(0.0));
        assertThrowsMessage("Price cannot less than zero: -1.0", IllegalArgumentException.class,
                () -> room.setPrice(-1.0));
        assertThrowsMessage("Price length is wrong: 1.234", IllegalArgumentException.class,
                () -> room.setPrice(1.234));
    }

    @Test
    public void testFreeStateBookAndCheckIn() {
        Room bookRoom = new Room(101, RoomType.STANDARD, 1, 100.0);
        String bookOut = capture(bookRoom::book);
        assertEquals(output("Book Room", 101), bookOut);
        assertTrue(bookRoom.getState() instanceof BookedState);

        Room checkInRoom = new Room(102, RoomType.STANDARD, 1, 100.0);
        String checkInOut = capture(checkInRoom::checkIn);
        assertEquals(output("Check In", 102), checkInOut);
        assertTrue(checkInRoom.getState() instanceof CheckInState);
    }

    @Test
    public void testFreeStateInvalidOperations() {
        assertEquals("RoomState: Free", new FreeTimeState().toString());

        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        assertThrowsMessage("Cannot unsubscribe under current state, RoomState: Free",
                IllegalStateException.class, room::unsubscribe);
        assertThrowsMessage("Cannot check out under current state, RoomState: Free",
                IllegalStateException.class, room::checkOut);
    }

    @Test
    public void testBookedStateUnsubscribeAndCheckIn() {
        Room unsubscribeRoom = new Room(101, RoomType.STANDARD, 1, 100.0);
        unsubscribeRoom.setState(new BookedState());
        String unsubscribeOut = capture(unsubscribeRoom::unsubscribe);
        assertEquals(output("Unsubscribe", 101), unsubscribeOut);
        assertTrue(unsubscribeRoom.getState() instanceof FreeTimeState);

        Room checkInRoom = new Room(102, RoomType.STANDARD, 1, 100.0);
        checkInRoom.setState(new BookedState());
        String checkInOut = capture(checkInRoom::checkIn);
        assertEquals(output("Check In", 102), checkInOut);
        assertTrue(checkInRoom.getState() instanceof CheckInState);
    }

    @Test
    public void testBookedStateInvalidOperations() {
        assertEquals("RoomState: Booked", new BookedState().toString());

        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new BookedState());
        assertThrowsMessage("Cannot book under current state, RoomState: Booked",
                IllegalStateException.class, room::book);
        assertThrowsMessage("Cannot check out under current state, RoomState: Booked",
                IllegalStateException.class, room::checkOut);
    }

    @Test
    public void testCheckInStateCheckOut() {
        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new CheckInState());
        String out = capture(room::checkOut);
        assertEquals(output("Check Out", 101), out);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testCheckInStateInvalidOperations() {
        assertEquals("RoomState: CheckIn", new CheckInState().toString());

        Room room = new Room(101, RoomType.STANDARD, 1, 100.0);
        room.setState(new CheckInState());
        assertThrowsMessage("Cannot book under current state, RoomState: CheckIn",
                IllegalStateException.class, room::book);
        assertThrowsMessage("Cannot unsubscribe under current state, RoomState: CheckIn",
                IllegalStateException.class, room::unsubscribe);
        assertThrowsMessage("Cannot check in under current state, RoomState: CheckIn",
                IllegalStateException.class, room::checkIn);
    }

    @Test
    public void testHotelInitializationAndMain() {
        assertNotNull(Hotel.rooms);
        assertTrue(Hotel.rooms.isEmpty());

        String out = capture(() -> Hotel.main(new String[]{}));
        assertEquals(Integer.MAX_VALUE + SEP, out);
    }

    @Test
    public void testQueryRoomFoundAndNotFound() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.ADVANCED, 102, 1);

        Room room = findRoom(102);
        String out = capture(() -> Hotel.queryRoom(102));
        assertEquals(room.toString(), out);

        assertThrowsMessage("Room not exist: 103", IllegalArgumentException.class,
                () -> Hotel.queryRoom(103));
    }

    @Test
    public void testAddRoomCreatesRoomsWithCalculatedPrices() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.ADVANCED, 102, 2);
        Hotel.addRoom(RoomType.DELUXE, 103, 4);

        assertEquals(3, Hotel.rooms.size());

        Room standard = findRoom(101);
        assertEquals(RoomType.STANDARD, standard.getType());
        assertEquals(1, standard.getCapacity());
        assertEquals(100.0, standard.getPrice(), 0.0001);

        Room advanced = findRoom(102);
        assertEquals(RoomType.ADVANCED, advanced.getType());
        assertEquals(2, advanced.getCapacity());
        assertEquals(180.0, advanced.getPrice(), 0.0001);

        Room deluxe = findRoom(103);
        assertEquals(RoomType.DELUXE, deluxe.getType());
        assertEquals(4, deluxe.getCapacity());
        assertEquals(320.0, deluxe.getPrice(), 0.0001);
    }

    @Test
    public void testAddRoomValidationAndDuplicate() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);

        assertThrowsMessage("Room Exist:101", IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 101, 1));
        assertThrowsMessage("Type not exists: Suite", IllegalArgumentException.class,
                () -> Hotel.addRoom("Suite", 102, 1));
        assertThrowsMessage("Capacity should between 0~10.", IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 103, 0));
        assertThrowsMessage("Illegal RoomCode: 100", IllegalArgumentException.class,
                () -> Hotel.addRoom(RoomType.STANDARD, 100, 1));

        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void testRemoveRoomFromList() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.STANDARD, 102, 1);

        Hotel.removeRoomFromList(101);
        assertEquals(1, Hotel.rooms.size());
        assertEquals(102, Hotel.rooms.get(0).getRoomCode());

        assertThrowsMessage("Room not Exist:101", IllegalArgumentException.class,
                () -> Hotel.removeRoomFromList(101));
    }

    @Test
    public void testPrintAllRoomsInfoSorting() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.ADVANCED, 102, 1);
        Hotel.addRoom(RoomType.DELUXE, 103, 1);
        Hotel.addRoom(RoomType.DELUXE, 104, 2);

        Room standard = findRoom(101);
        Room advanced = findRoom(102);
        Room deluxe103 = findRoom(103);
        Room deluxe104 = findRoom(104);

        advanced.setState(new BookedState());
        deluxe103.setState(new CheckInState());

        String expected = deluxe104.toString()
                + standard.toString()
                + deluxe103.toString()
                + advanced.toString();

        String out = capture(Hotel::printAllRoomsInfo);
        assertEquals(expected, out);
    }

    @Test
    public void testGetFreeRoomsSortingAndFiltering() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.ADVANCED, 102, 1);
        Hotel.addRoom(RoomType.DELUXE, 103, 1);
        Hotel.addRoom(RoomType.DELUXE, 104, 2);
        Hotel.addRoom(RoomType.DELUXE, 105, 1);
        Hotel.addRoom(RoomType.ADVANCED, 106, 1);
        Hotel.addRoom(RoomType.STANDARD, 107, 1);

        findRoom(106).setState(new BookedState());
        findRoom(107).setState(new CheckInState());

        List<Room> freeRooms = Hotel.getFreeRooms();
        assertEquals(5, freeRooms.size());
        assertEquals(104, freeRooms.get(0).getRoomCode());
        assertEquals(105, freeRooms.get(1).getRoomCode());
        assertEquals(103, freeRooms.get(2).getRoomCode());
        assertEquals(102, freeRooms.get(3).getRoomCode());
        assertEquals(101, freeRooms.get(4).getRoomCode());
    }

    @Test
    public void testGetFreeRoomsEmpty() {
        assertTrue(Hotel.getFreeRooms().isEmpty());
    }

    @Test
    public void testManagerCheckInMoreThanSevenDays() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        final double[] result = new double[1];

        String out = capture(() -> {
            result[0] = manager.checkIn(8, 101);
        });

        assertEquals(output("Check In", 101), out);
        assertEquals(640.0, result[0], 0.0001);
        assertTrue(findRoom(101).getState() instanceof CheckInState);
    }

    @Test
    public void testManagerCheckInSevenDaysDiscount() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        final double[] result = new double[1];

        String out = capture(() -> {
            result[0] = manager.checkIn(7, 101);
        });

        assertEquals(output("Check In", 101), out);
        assertEquals(630.0, result[0], 0.0001);
        assertTrue(findRoom(101).getState() instanceof CheckInState);
    }

    @Test
    public void testManagerCheckInShortStay() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        final double[] result = new double[1];

        String out = capture(() -> {
            result[0] = manager.checkIn(3, 101);
        });

        assertEquals(output("Check In", 101), out);
        assertEquals(300.0, result[0], 0.0001);
        assertTrue(findRoom(101).getState() instanceof CheckInState);
    }

    @Test
    public void testManagerCheckInInvalidDays() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        final IllegalArgumentException[] error = new IllegalArgumentException[1];

        String out = capture(() -> {
            try {
                manager.checkIn(0, 101);
                fail("Expected IllegalArgumentException");
            } catch (IllegalArgumentException e) {
                error[0] = e;
            }
        });

        assertNotNull(error[0]);
        assertEquals("Days should larger than zero.", error[0].getMessage());
        assertEquals(output("Check In", 101), out);
        assertTrue(findRoom(101).getState() instanceof CheckInState);
    }

    @Test
    public void testManagerCheckInRoomNotFound() {
        assertThrowsMessage("Room not exists: 999", NullPointerException.class,
                () -> manager.checkIn(1, 999));
    }

    @Test
    public void testManagerTransferPriceToRoman() {
        assertEquals("I", manager.transferPrice(1));
        assertEquals("II", manager.transferPrice(1.6));
        assertEquals("IV", manager.transferPrice(4));
        assertEquals("IX", manager.transferPrice(9));
        assertEquals("XIV", manager.transferPrice(14));
        assertEquals("XL", manager.transferPrice(40));
        assertEquals("XC", manager.transferPrice(90));
        assertEquals("CD", manager.transferPrice(400));
        assertEquals("CM", manager.transferPrice(900));
        assertEquals("M", manager.transferPrice(1000));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999));
        assertEquals("", manager.transferPrice(0));
        assertEquals("I", manager.transferPrice(0.6));
    }

    @Test
    public void testManagerTransferPriceOutOfRange() {
        assertNull(manager.transferPrice(-1));
        assertNull(manager.transferPrice(4000));
    }

    private static String capture(Runnable action) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintStream old = System.out;
        PrintStream ps = new PrintStream(out);
        try {
            System.setOut(ps);
            action.run();
        } finally {
            ps.flush();
            System.setOut(old);
        }
        return out.toString();
    }

    private static String output(String operation, int roomCode) {
        return "Operation: " + operation + SEP
                + "Room: " + roomCode + SEP
                + "Result: Success" + SEP;
    }

    private static Room findRoom(int roomCode) {
        for (Room room : Hotel.rooms) {
            if (room.getRoomCode() == roomCode) {
                return room;
            }
        }
        throw new AssertionError("Room not found: " + roomCode);
    }

    private static void assertThrowsMessage(String expectedMessage,
                                            Class<? extends Throwable> expectedType,
                                            Runnable action) {
        try {
            action.run();
            fail("Expected " + expectedType.getSimpleName());
        } catch (Throwable t) {
            if (!expectedType.isInstance(t)) {
                fail("Expected " + expectedType.getName() + " but was " + t.getClass().getName());
            }
            assertEquals(expectedMessage, t.getMessage());
        }
    }
}

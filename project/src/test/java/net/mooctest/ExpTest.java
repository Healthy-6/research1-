package net.mooctest;

import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class ExpTest {

    @Before
    public void setUp() {
        new Hotel();
    }

    private void assertException(Class<? extends Exception> expectedType, String expectedMessage, Runnable runnable) {
        try {
            runnable.run();
            fail("Expected " + expectedType.getName() + " but no exception was thrown");
        } catch (Exception e) {
            assertEquals(expectedType, e.getClass());
            if (expectedMessage != null) {
                assertEquals(expectedMessage, e.getMessage());
            }
        }
    }

    @Test
    public void testRoomDefaultConstructorAndSetters() {
        Room room = new Room();
        assertEquals(0, room.getRoomCode());
        assertNull(room.getType());
        assertEquals(0, room.getCapacity());
        assertEquals(0.0, room.getPrice(), 0.001);
        assertTrue(room.getState() instanceof FreeTimeState);
        assertEquals("RoomState: Free", room.getState().toString());

        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());
        room.setType("Standard Room");
        assertEquals("Standard Room", room.getType());
        room.setCapacity(2);
        assertEquals(2, room.getCapacity());
        room.setPrice(123.45);
        assertEquals(123.45, room.getPrice(), 0.001);

        RoomState state = new BookedState();
        room.setState(state);
        assertSame(state, room.getState());
        assertTrue(room.getState() instanceof BookedState);

        Room room2 = new Room();
        room2.setState(new CheckInState());
        assertTrue(room2.getState() instanceof CheckInState);
    }

    @Test
    public void testRoomSetRoomCodeInvalid() {
        assertException(IllegalArgumentException.class, "Illegal RoomCode: 100",
                () -> new Room().setRoomCode(100));
        assertException(IllegalArgumentException.class, "Illegal RoomCode: 1000",
                () -> new Room().setRoomCode(1000));
        assertException(IllegalArgumentException.class, "Illegal RoomCode: 200",
                () -> new Room().setRoomCode(200));

        Room room = new Room();
        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());
        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());
    }

    @Test
    public void testRoomSetTypeInvalid() {
        assertException(IllegalArgumentException.class, "Type not exists: Invalid",
                () -> new Room().setType("Invalid"));
        assertException(IllegalArgumentException.class, "Type not exists: null",
                () -> new Room().setType(null));

        Room room = new Room();
        room.setType("Advanced Room");
        assertEquals("Advanced Room", room.getType());
        room.setType("Deluxe Room");
        assertEquals("Deluxe Room", room.getType());
        room.setType("Standard Room");
        assertEquals("Standard Room", room.getType());
    }

    @Test
    public void testRoomSetCapacityInvalid() {
        assertException(IllegalArgumentException.class, "Capacity should between 0~10.",
                () -> new Room().setCapacity(0));
        assertException(IllegalArgumentException.class, "Capacity should between 0~10.",
                () -> new Room().setCapacity(11));

        Room room = new Room();
        room.setCapacity(1);
        assertEquals(1, room.getCapacity());
        room.setCapacity(10);
        assertEquals(10, room.getCapacity());
    }

    @Test
    public void testRoomSetPriceInvalid() {
        assertException(IllegalArgumentException.class, "Price cannot less than zero: 0.0",
                () -> new Room().setPrice(0));
        assertException(IllegalArgumentException.class, "Price cannot less than zero: -1.0",
                () -> new Room().setPrice(-1.0));
        assertException(IllegalArgumentException.class, "Price length is wrong: 1.234",
                () -> new Room().setPrice(1.234));

        Room room = new Room();
        room.setPrice(100.0);
        assertEquals(100.0, room.getPrice(), 0.001);
        room.setPrice(123.45);
        assertEquals(123.45, room.getPrice(), 0.001);
    }

    @Test
    public void testRoomToString() {
        Room room = new Room(101, "Standard Room", 2, 123.45);
        String ls = System.lineSeparator();
        String expected = "RoomCode: 101" + ls
                + "RoomType: Standard Room" + ls
                + "Capacity: 2" + ls
                + "RoomState: Free" + ls
                + "Price: 123.45" + ls;
        assertEquals(expected, room.toString());
    }

    @Test
    public void testFreeTimeStateTransitions() {
        String ls = System.lineSeparator();

        Room room = new Room(101, "Standard Room", 2, 100.0);
        PrintStream old = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            room.book();
        } finally {
            System.setOut(old);
        }
        assertTrue(room.getState() instanceof BookedState);
        String expected = "Operation: Book Room" + ls
                + "Room: 101" + ls
                + "Result: Success" + ls;
        assertEquals(expected, out.toString());

        Room room2 = new Room(102, "Advanced Room", 2, 100.0);
        out = new ByteArrayOutputStream();
        old = System.out;
        try {
            System.setOut(new PrintStream(out, true));
            room2.checkIn();
        } finally {
            System.setOut(old);
        }
        assertTrue(room2.getState() instanceof CheckInState);
        expected = "Operation: Check In" + ls
                + "Room: 102" + ls
                + "Result: Success" + ls;
        assertEquals(expected, out.toString());
    }

    @Test
    public void testBookedStateTransitions() {
        String ls = System.lineSeparator();

        Room room = new Room(101, "Standard Room", 2, 100.0);
        room.setState(new BookedState());

        PrintStream old = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            room.unsubscribe();
        } finally {
            System.setOut(old);
        }
        assertTrue(room.getState() instanceof FreeTimeState);
        String expected = "Operation: Unsubscribe" + ls
                + "Room: 101" + ls
                + "Result: Success" + ls;
        assertEquals(expected, out.toString());

        room.setState(new BookedState());
        out = new ByteArrayOutputStream();
        old = System.out;
        try {
            System.setOut(new PrintStream(out, true));
            room.checkIn();
        } finally {
            System.setOut(old);
        }
        assertTrue(room.getState() instanceof CheckInState);
        expected = "Operation: Check In" + ls
                + "Room: 101" + ls
                + "Result: Success" + ls;
        assertEquals(expected, out.toString());
    }

    @Test
    public void testCheckInStateTransition() {
        String ls = System.lineSeparator();

        Room room = new Room(101, "Standard Room", 2, 100.0);
        room.setState(new CheckInState());

        PrintStream old = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            room.checkOut();
        } finally {
            System.setOut(old);
        }
        assertTrue(room.getState() instanceof FreeTimeState);
        String expected = "Operation: Check Out" + ls
                + "Room: 101" + ls
                + "Result: Success" + ls;
        assertEquals(expected, out.toString());
    }

    @Test
    public void testInvalidStateOperations() {
        Room room = new Room(101, "Standard Room", 2, 100.0);

        assertException(IllegalStateException.class,
                "Cannot unsubscribe under current state, RoomState: Free",
                room::unsubscribe);
        assertException(IllegalStateException.class,
                "Cannot check out under current state, RoomState: Free",
                room::checkOut);

        room.setState(new BookedState());
        assertException(IllegalStateException.class,
                "Cannot book under current state, RoomState: Booked",
                room::book);
        assertException(IllegalStateException.class,
                "Cannot check out under current state, RoomState: Booked",
                room::checkOut);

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
    public void testHotelConstructorResetsRooms() {
        Hotel.rooms.add(new Room(101, "Standard Room", 1, 100.0));
        assertEquals(1, Hotel.rooms.size());
        new Hotel();
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testHotelMain() {
        String ls = System.lineSeparator();
        PrintStream old = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            Hotel.main(new String[0]);
        } finally {
            System.setOut(old);
        }
        assertEquals(Integer.MAX_VALUE + ls, out.toString());
    }

    @Test
    public void testQueryRoom() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        Hotel.rooms.add(room);

        PrintStream old = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            Hotel.queryRoom(101);
        } finally {
            System.setOut(old);
        }
        assertEquals(room.toString(), out.toString());

        assertException(IllegalArgumentException.class, "Room not exist: 999",
                () -> Hotel.queryRoom(999));
    }

    @Test
    public void testPrintAllRoomsInfo() {
        Room r1 = new Room(101, "Standard Room", 1, 100.0);
        Room r2 = new Room(102, "Advanced Room", 2, 200.0);
        Room r3 = new Room(103, "Deluxe Room", 3, 300.0);
        Room r4 = new Room(104, "Standard Room", 1, 400.0);
        r3.setState(new BookedState());
        r4.setState(new CheckInState());
        Hotel.rooms.add(r1);
        Hotel.rooms.add(r2);
        Hotel.rooms.add(r3);
        Hotel.rooms.add(r4);

        PrintStream old = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            Hotel.printAllRoomsInfo();
        } finally {
            System.setOut(old);
        }

        String expected = r2.toString() + r1.toString() + r4.toString() + r3.toString();
        assertEquals(expected, out.toString());
    }

    @Test
    public void testPrintAllRoomsInfoEmpty() {
        PrintStream old = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            Hotel.printAllRoomsInfo();
        } finally {
            System.setOut(old);
        }
        assertEquals("", out.toString());
    }

    @Test
    public void testGetFreeRooms() {
        Room r1 = new Room(101, "Standard Room", 1, 100.0);
        Room r2 = new Room(102, "Advanced Room", 2, 200.0);
        Room r3 = new Room(103, "Deluxe Room", 3, 300.0);
        Room r4 = new Room(104, "Standard Room", 1, 400.0);
        Room r5 = new Room(105, "Deluxe Room", 2, 500.0);
        r5.setState(new BookedState());
        Hotel.rooms.add(r1);
        Hotel.rooms.add(r2);
        Hotel.rooms.add(r3);
        Hotel.rooms.add(r4);
        Hotel.rooms.add(r5);

        List<Room> freeRooms = Hotel.getFreeRooms();
        assertEquals(Arrays.asList(r3, r2, r4, r1), freeRooms);
    }

    @Test
    public void testAddRoomSuccess() {
        Hotel.addRoom("Standard Room", 101, 1);
        assertEquals(1, Hotel.rooms.size());
        Room r1 = Hotel.rooms.get(0);
        assertEquals(101, r1.getRoomCode());
        assertEquals("Standard Room", r1.getType());
        assertEquals(1, r1.getCapacity());
        assertEquals(100.0, r1.getPrice(), 0.001);
        assertEquals("RoomState: Free", r1.getState().toString());

        Hotel.addRoom("Advanced Room", 102, 2);
        Room r2 = Hotel.rooms.get(1);
        assertEquals(180.0, r2.getPrice(), 0.001);

        Hotel.addRoom("Deluxe Room", 103, 4);
        Room r3 = Hotel.rooms.get(2);
        assertEquals(320.0, r3.getPrice(), 0.001);
    }

    @Test
    public void testAddRoomExceptions() {
        Hotel.addRoom("Standard Room", 101, 1);

        assertException(IllegalArgumentException.class, "Room Exist:101",
                () -> Hotel.addRoom("Standard Room", 101, 1));
        assertException(IllegalArgumentException.class, "Type not exists: Invalid",
                () -> Hotel.addRoom("Invalid", 102, 1));
        assertException(IllegalArgumentException.class, "Illegal RoomCode: 100",
                () -> Hotel.addRoom("Standard Room", 100, 1));
        assertException(IllegalArgumentException.class, "Capacity should between 0~10.",
                () -> Hotel.addRoom("Standard Room", 102, 0));
        assertException(IllegalArgumentException.class, "Capacity should between 0~10.",
                () -> Hotel.addRoom("Standard Room", 103, 11));
    }

    @Test
    public void testRemoveRoomFromList() {
        Room room = new Room(101, "Standard Room", 1, 100.0);
        Hotel.rooms.add(room);

        Hotel.removeRoomFromList(101);
        assertTrue(Hotel.rooms.isEmpty());

        assertException(IllegalArgumentException.class, "Room not Exist:999",
                () -> Hotel.removeRoomFromList(999));
    }

    @Test
    public void testManagerCheckInDiscounts() {
        Hotel.addRoom("Standard Room", 101, 1);
        Hotel.addRoom("Standard Room", 102, 1);
        Hotel.addRoom("Standard Room", 103, 1);
        Room r1 = Hotel.rooms.get(0);
        Room r2 = Hotel.rooms.get(1);
        Room r3 = Hotel.rooms.get(2);
        Manager manager = new Manager();

        double res1;
        double res2;
        double res3;

        PrintStream old = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            res1 = manager.checkIn(8, 101);
            res2 = manager.checkIn(7, 102);
            res3 = manager.checkIn(3, 103);
        } finally {
            System.setOut(old);
        }

        assertEquals(640.0, res1, 0.001);
        assertEquals(630.0, res2, 0.001);
        assertEquals(300.0, res3, 0.001);
        assertTrue(r1.getState() instanceof CheckInState);
        assertTrue(r2.getState() instanceof CheckInState);
        assertTrue(r3.getState() instanceof CheckInState);

        String output = out.toString();
        assertTrue(output.contains("Room: 101"));
        assertTrue(output.contains("Room: 102"));
        assertTrue(output.contains("Room: 103"));
        assertTrue(output.contains("Operation: Check In"));
        assertTrue(output.contains("Result: Success"));
    }

    @Test
    public void testManagerCheckInRoomNotExists() {
        assertException(NullPointerException.class, "Room not exists: 999",
                () -> new Manager().checkIn(1, 999));
    }

    @Test
    public void testManagerCheckInDaysNotPositive() {
        Hotel.addRoom("Standard Room", 101, 1);
        Room room = Hotel.rooms.get(0);
        Manager manager = new Manager();

        PrintStream old = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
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
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void testManagerTransferPrice() {
        Manager manager = new Manager();

        assertEquals("", manager.transferPrice(0));
        assertEquals("I", manager.transferPrice(1));
        assertEquals("IV", manager.transferPrice(4));
        assertEquals("IX", manager.transferPrice(9));
        assertEquals("XIV", manager.transferPrice(14));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999));
        assertEquals("MMMDCCCLXXXVIII", manager.transferPrice(3888));
        assertEquals("CMXLIV", manager.transferPrice(944));
        assertEquals("CDXCIX", manager.transferPrice(499));
        assertEquals("LV", manager.transferPrice(55));
        assertNull(manager.transferPrice(4000));
        assertNull(manager.transferPrice(-1));
        assertEquals("III", manager.transferPrice(2.5));
        assertEquals("II", manager.transferPrice(2.4));
    }
}

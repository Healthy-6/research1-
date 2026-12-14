package net.mooctest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

public class ExpTest {

    private static final String SEP = System.getProperty("line.separator");

    @Before
    public void setUp() {
        new Hotel();
    }

    // ==================== Room ====================

    @Test
    public void testRoomDefaultConstructor() {
        Room room = new Room();
        assertEquals(0, room.getRoomCode());
        assertNull(room.getType());
        assertEquals(0, room.getCapacity());
        assertEquals(0.0, room.getPrice(), 0.0);
        assertTrue(room.getState() instanceof FreeTimeState);
        assertEquals("RoomCode: 0" + SEP
                + "RoomType: null" + SEP
                + "Capacity: 0" + SEP
                + "RoomState: Free" + SEP
                + "Price: 0.0" + SEP, room.toString());
    }

    @Test
    public void testRoomFullConstructor() {
        Room room = new Room(201, RoomType.STANDARD, 2, 120.5);
        assertEquals(201, room.getRoomCode());
        assertEquals(RoomType.STANDARD, room.getType());
        assertEquals(2, room.getCapacity());
        assertEquals(120.5, room.getPrice(), 0.0000001);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testRoomToString() {
        Room room = new Room(201, RoomType.STANDARD, 2, 120.5);
        assertEquals("RoomCode: 201" + SEP
                + "RoomType: Standard Room" + SEP
                + "Capacity: 2" + SEP
                + "RoomState: Free" + SEP
                + "Price: 120.5" + SEP, room.toString());
    }

    @Test
    public void testSetRoomCodeValid() {
        Room room = new Room();
        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());
        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());
        room.setRoomCode(201);
        assertEquals(201, room.getRoomCode());
    }

    @Test
    public void testSetRoomCodeTooSmall() {
        Room room = new Room();
        try {
            room.setRoomCode(100);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Illegal RoomCode: 100", e.getMessage());
        }
    }

    @Test
    public void testSetRoomCodeTooLarge() {
        Room room = new Room();
        try {
            room.setRoomCode(1000);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Illegal RoomCode: 1000", e.getMessage());
        }
    }

    @Test
    public void testSetRoomCodeContainsDoubleZero() {
        Room room = new Room();
        try {
            room.setRoomCode(300);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Illegal RoomCode: 300", e.getMessage());
        }
    }

    @Test
    public void testSetRoomCodeInConstructorIsChecked() {
        try {
            new Room(100, RoomType.STANDARD, 1, 100.0);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Illegal RoomCode: 100", e.getMessage());
        }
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
        Room room = new Room();
        try {
            room.setType("Suite Room");
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Type not exists: Suite Room", e.getMessage());
        }
    }

    @Test
    public void testSetCapacityBoundaries() {
        Room room = new Room();
        room.setCapacity(1);
        assertEquals(1, room.getCapacity());
        room.setCapacity(10);
        assertEquals(10, room.getCapacity());
    }

    @Test
    public void testSetCapacityTooSmall() {
        Room room = new Room();
        try {
            room.setCapacity(0);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Capacity should between 0~10.", e.getMessage());
        }
    }

    @Test
    public void testSetCapacityTooLarge() {
        Room room = new Room();
        try {
            room.setCapacity(11);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Capacity should between 0~10.", e.getMessage());
        }
    }

    @Test
    public void testSetPriceValid() {
        Room room = new Room();
        room.setPrice(100);
        assertEquals(100.0, room.getPrice(), 0.0000001);
        room.setPrice(12.34);
        assertEquals(12.34, room.getPrice(), 0.0000001);
        room.setPrice(0.01);
        assertEquals(0.01, room.getPrice(), 0.0000001);
    }

    @Test
    public void testSetPriceNotPositive() {
        Room room = new Room();
        try {
            room.setPrice(0);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().startsWith("Price cannot less than zero"));
        }
    }

    @Test
    public void testSetPriceTooManyDecimals() {
        Room room = new Room();
        try {
            room.setPrice(12.345);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().startsWith("Price length is wrong"));
        }
    }

    @Test
    public void testBookFromFreeState() {
        Room room = new Room(123, RoomType.STANDARD, 2, 150.0);
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            room.book();
        } finally {
            System.setOut(original);
        }
        assertEquals("Operation: Book Room" + SEP
                + "Room: 123" + SEP
                + "Result: Success" + SEP, out.toString());
        assertTrue(room.getState() instanceof BookedState);
    }

    @Test
    public void testCheckInFromFreeState() {
        Room room = new Room(123, RoomType.STANDARD, 2, 150.0);
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            room.checkIn();
        } finally {
            System.setOut(original);
        }
        assertEquals("Operation: Check In" + SEP
                + "Room: 123" + SEP
                + "Result: Success" + SEP, out.toString());
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void testUnsubscribeFromFreeStateThrows() {
        Room room = new Room(123, RoomType.STANDARD, 2, 150.0);
        try {
            room.unsubscribe();
            fail("IllegalStateException expected");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().contains("RoomState: Free"));
        }
    }

    @Test
    public void testCheckOutFromFreeStateThrows() {
        Room room = new Room(123, RoomType.STANDARD, 2, 150.0);
        try {
            room.checkOut();
            fail("IllegalStateException expected");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().contains("RoomState: Free"));
        }
    }

    @Test
    public void testBookFromBookedStateThrows() {
        Room room = new Room(123, RoomType.STANDARD, 2, 150.0);
        room.setState(new BookedState());
        try {
            room.book();
            fail("IllegalStateException expected");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().contains("RoomState: Booked"));
        }
    }

    @Test
    public void testCheckOutFromBookedStateThrows() {
        Room room = new Room(123, RoomType.STANDARD, 2, 150.0);
        room.setState(new BookedState());
        try {
            room.checkOut();
            fail("IllegalStateException expected");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().contains("RoomState: Booked"));
        }
    }

    @Test
    public void testUnsubscribeFromBookedState() {
        Room room = new Room(123, RoomType.STANDARD, 2, 150.0);
        room.setState(new BookedState());
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            room.unsubscribe();
        } finally {
            System.setOut(original);
        }
        assertEquals("Operation: Unsubscribe" + SEP
                + "Room: 123" + SEP
                + "Result: Success" + SEP, out.toString());
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testCheckInFromBookedState() {
        Room room = new Room(123, RoomType.STANDARD, 2, 150.0);
        room.setState(new BookedState());
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            room.checkIn();
        } finally {
            System.setOut(original);
        }
        assertEquals("Operation: Check In" + SEP
                + "Room: 123" + SEP
                + "Result: Success" + SEP, out.toString());
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void testCheckOutFromCheckInState() {
        Room room = new Room(123, RoomType.STANDARD, 2, 150.0);
        room.setState(new CheckInState());
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            room.checkOut();
        } finally {
            System.setOut(original);
        }
        assertEquals("Operation: Check Out" + SEP
                + "Room: 123" + SEP
                + "Result: Success" + SEP, out.toString());
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testIllegalOperationsFromCheckInState() {
        Room room = new Room(123, RoomType.STANDARD, 2, 150.0);
        room.setState(new CheckInState());
        try {
            room.book();
            fail("IllegalStateException expected");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().contains("RoomState: CheckIn"));
        }
        try {
            room.unsubscribe();
            fail("IllegalStateException expected");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().contains("RoomState: CheckIn"));
        }
        try {
            room.checkIn();
            fail("IllegalStateException expected");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().contains("RoomState: CheckIn"));
        }
    }

    @Test
    public void testRoomFullLifecycleWithBookAndCheckIn() {
        Room room = new Room(201, RoomType.ADVANCED, 2, 150.0);
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            room.book();
            assertTrue(room.getState() instanceof BookedState);
            room.checkIn();
            assertTrue(room.getState() instanceof CheckInState);
            room.checkOut();
            assertTrue(room.getState() instanceof FreeTimeState);
        } finally {
            System.setOut(original);
        }
        assertEquals("Operation: Book Room" + SEP
                + "Room: 201" + SEP
                + "Result: Success" + SEP
                + "Operation: Check In" + SEP
                + "Room: 201" + SEP
                + "Result: Success" + SEP
                + "Operation: Check Out" + SEP
                + "Room: 201" + SEP
                + "Result: Success" + SEP, out.toString());
    }

    @Test
    public void testRoomLifecycleWithUnsubscribe() {
        Room room = new Room(201, RoomType.DELUXE, 2, 240.0);
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            room.book();
            assertTrue(room.getState() instanceof BookedState);
            room.unsubscribe();
            assertTrue(room.getState() instanceof FreeTimeState);
        } finally {
            System.setOut(original);
        }
        assertEquals("Operation: Book Room" + SEP
                + "Room: 201" + SEP
                + "Result: Success" + SEP
                + "Operation: Unsubscribe" + SEP
                + "Room: 201" + SEP
                + "Result: Success" + SEP, out.toString());
    }

    @Test
    public void testStateToString() {
        assertEquals("RoomState: Free", new FreeTimeState().toString());
        assertEquals("RoomState: Booked", new BookedState().toString());
        assertEquals("RoomState: CheckIn", new CheckInState().toString());
    }

    // ==================== Hotel ====================

    @Test
    public void testNewHotelClearsRoomList() {
        Hotel.rooms.add(new Room(101, RoomType.STANDARD, 1, 100.0));
        assertEquals(1, Hotel.rooms.size());
        new Hotel();
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomStandardPrice() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        assertEquals(1, Hotel.rooms.size());
        Room room = Hotel.rooms.get(0);
        assertEquals(101, room.getRoomCode());
        assertEquals(RoomType.STANDARD, room.getType());
        assertEquals(2, room.getCapacity());
        assertEquals(120.0, room.getPrice(), 0.0000001);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testAddRoomCapacityOnePrice() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        assertEquals(100.0, Hotel.rooms.get(0).getPrice(), 0.0000001);
    }

    @Test
    public void testAddRoomAdvancedPrice() {
        Hotel.addRoom(RoomType.ADVANCED, 102, 2);
        assertEquals(180.0, Hotel.rooms.get(0).getPrice(), 0.0000001);
    }

    @Test
    public void testAddRoomDeluxePrice() {
        Hotel.addRoom(RoomType.DELUXE, 103, 3);
        assertEquals(280.0, Hotel.rooms.get(0).getPrice(), 0.0000001);
    }

    @Test
    public void testAddRoomCapacityFour() {
        Hotel.addRoom(RoomType.STANDARD, 104, 4);
        assertEquals(160.0, Hotel.rooms.get(0).getPrice(), 0.0000001);
        assertEquals(4, Hotel.rooms.get(0).getCapacity());
    }

    @Test
    public void testAddRoomDuplicateCode() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        try {
            Hotel.addRoom(RoomType.DELUXE, 101, 2);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Room Exist:101", e.getMessage());
        }
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void testAddRoomIllegalType() {
        try {
            Hotel.addRoom("Suite Room", 101, 1);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Type not exists: Suite Room", e.getMessage());
        }
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomIllegalCapacityTooSmall() {
        try {
            Hotel.addRoom(RoomType.STANDARD, 101, 0);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Capacity should between 0~10.", e.getMessage());
        }
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomIllegalCapacityTooLarge() {
        try {
            Hotel.addRoom(RoomType.STANDARD, 101, 11);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Capacity should between 0~10.", e.getMessage());
        }
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testAddRoomIllegalRoomCode() {
        try {
            Hotel.addRoom(RoomType.STANDARD, 500, 1);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Illegal RoomCode: 500", e.getMessage());
        }
        assertTrue(Hotel.rooms.isEmpty());
    }

    @Test
    public void testQueryRoomPrintsInfo() {
        Hotel.addRoom(RoomType.DELUXE, 101, 2);
        Room room = Hotel.rooms.get(0);
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            Hotel.queryRoom(101);
        } finally {
            System.setOut(original);
        }
        assertEquals(room.toString(), out.toString());
    }

    @Test
    public void testQueryRoomNotExist() {
        try {
            Hotel.queryRoom(555);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Room not exist: 555", e.getMessage());
        }
    }

    @Test
    public void testRemoveRoom() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        Hotel.addRoom(RoomType.STANDARD, 202, 1);
        Hotel.removeRoomFromList(101);
        assertEquals(1, Hotel.rooms.size());
        assertEquals(202, Hotel.rooms.get(0).getRoomCode());
    }

    @Test
    public void testRemoveRoomNotExist() {
        Hotel.addRoom(RoomType.STANDARD, 101, 1);
        try {
            Hotel.removeRoomFromList(555);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Room not Exist:555", e.getMessage());
        }
        assertEquals(1, Hotel.rooms.size());
    }

    @Test
    public void testPrintAllRoomsInfoEmpty() {
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            Hotel.printAllRoomsInfo();
        } finally {
            System.setOut(original);
        }
        assertEquals("", out.toString());
    }

    @Test
    public void testPrintAllRoomsInfoSortsByTypeThenPriceThenCode() {
        Room standardCheap = new Room(101, RoomType.STANDARD, 1, 100.0);
        Room deluxe = new Room(102, RoomType.DELUXE, 1, 200.0);
        Room advanced = new Room(103, RoomType.ADVANCED, 1, 150.0);
        Room standardExpensive = new Room(104, RoomType.STANDARD, 1, 300.0);
        Hotel.rooms.add(standardCheap);
        Hotel.rooms.add(deluxe);
        Hotel.rooms.add(advanced);
        Hotel.rooms.add(standardExpensive);

        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            Hotel.printAllRoomsInfo();
        } finally {
            System.setOut(original);
        }
        assertEquals(advanced.toString() + deluxe.toString()
                + standardExpensive.toString() + standardCheap.toString(), out.toString());
    }

    @Test
    public void testPrintAllRoomsInfoSortsByState() {
        Room free = new Room(111, RoomType.STANDARD, 1, 100.0);
        Room booked = new Room(112, RoomType.STANDARD, 1, 100.0);
        Room checkedIn = new Room(113, RoomType.STANDARD, 1, 100.0);
        Hotel.rooms.add(free);
        Hotel.rooms.add(booked);
        Hotel.rooms.add(checkedIn);

        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            booked.book();
            checkedIn.checkIn();
            out.reset();
            Hotel.printAllRoomsInfo();
        } finally {
            System.setOut(original);
        }
        assertEquals(free.toString() + checkedIn.toString() + booked.toString(), out.toString());
    }

    @Test
    public void testPrintAllRoomsInfoSameTypeAndStateOrderedByPriceAndCode() {
        Room expensive = new Room(121, RoomType.STANDARD, 1, 300.0);
        Room cheapLow = new Room(123, RoomType.STANDARD, 1, 100.0);
        Room cheapHigh = new Room(124, RoomType.STANDARD, 1, 100.0);
        Hotel.rooms.add(cheapLow);
        Hotel.rooms.add(cheapHigh);
        Hotel.rooms.add(expensive);

        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            Hotel.printAllRoomsInfo();
        } finally {
            System.setOut(original);
        }
        assertEquals(expensive.toString() + cheapHigh.toString() + cheapLow.toString(), out.toString());
    }

    @Test
    public void testGetFreeRoomsOrder() {
        Room standardCheap = new Room(101, RoomType.STANDARD, 1, 100.0);
        Room standardExpensive = new Room(105, RoomType.STANDARD, 1, 200.0);
        Room advanced = new Room(103, RoomType.ADVANCED, 1, 150.0);
        Room deluxe = new Room(104, RoomType.DELUXE, 1, 200.0);
        Room booked = new Room(106, RoomType.STANDARD, 1, 300.0);
        Hotel.rooms.add(standardCheap);
        Hotel.rooms.add(standardExpensive);
        Hotel.rooms.add(advanced);
        Hotel.rooms.add(deluxe);
        Hotel.rooms.add(booked);
        booked.setState(new BookedState());

        List<Room> free = Hotel.getFreeRooms();
        assertEquals(4, free.size());
        assertSame(deluxe, free.get(0));
        assertSame(advanced, free.get(1));
        assertSame(standardExpensive, free.get(2));
        assertSame(standardCheap, free.get(3));
    }

    @Test
    public void testGetFreeRoomsEmptyWhenNoRooms() {
        List<Room> free = Hotel.getFreeRooms();
        assertTrue(free.isEmpty());
    }

    @Test
    public void testGetFreeRoomsEmptyWhenAllOccupied() {
        Room booked = new Room(101, RoomType.STANDARD, 1, 100.0);
        Room checkedIn = new Room(102, RoomType.STANDARD, 1, 100.0);
        booked.setState(new BookedState());
        checkedIn.setState(new CheckInState());
        Hotel.rooms.add(booked);
        Hotel.rooms.add(checkedIn);
        List<Room> free = Hotel.getFreeRooms();
        assertTrue(free.isEmpty());
    }

    @Test
    public void testHotelMain() {
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out, true));
            Hotel.main(new String[0]);
        } finally {
            System.setOut(original);
        }
        assertEquals(Integer.MAX_VALUE + SEP, out.toString());
    }

    // ==================== Manager ====================

    @Test
    public void testManagerCheckInNormalPrice() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        Manager manager = new Manager();
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        double cost;
        try {
            System.setOut(new PrintStream(out, true));
            cost = manager.checkIn(3, 101);
        } finally {
            System.setOut(original);
        }
        assertEquals(360.0, cost, 0.000001);
        assertTrue(Hotel.rooms.get(0).getState() instanceof CheckInState);
        assertEquals("Operation: Check In" + SEP
                + "Room: 101" + SEP
                + "Result: Success" + SEP, out.toString());
    }

    @Test
    public void testManagerCheckInDiscounts() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        Hotel.addRoom(RoomType.STANDARD, 102, 2);
        Hotel.addRoom(RoomType.STANDARD, 103, 2);
        Hotel.addRoom(RoomType.STANDARD, 104, 2);
        Manager manager = new Manager();
        PrintStream original = System.out;
        double fourDays;
        double sevenDays;
        double eightDays;
        double oneDay;
        try {
            System.setOut(new PrintStream(new ByteArrayOutputStream(), true));
            fourDays = manager.checkIn(4, 101);
            sevenDays = manager.checkIn(7, 102);
            eightDays = manager.checkIn(8, 103);
            oneDay = manager.checkIn(1, 104);
        } finally {
            System.setOut(original);
        }
        assertEquals(432.0, fourDays, 0.000001);
        assertEquals(756.0, sevenDays, 0.000001);
        assertEquals(768.0, eightDays, 0.000001);
        assertEquals(120.0, oneDay, 0.000001);
    }

    @Test
    public void testManagerCheckInNonPositiveDays() {
        Hotel.addRoom(RoomType.STANDARD, 101, 2);
        Manager manager = new Manager();
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(new ByteArrayOutputStream(), true));
            manager.checkIn(0, 101);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            assertEquals("Days should larger than zero.", e.getMessage());
        } finally {
            System.setOut(original);
        }
    }

    @Test
    public void testManagerCheckInRoomNotExist() {
        Manager manager = new Manager();
        try {
            manager.checkIn(2, 555);
            fail("NullPointerException expected");
        } catch (NullPointerException e) {
            assertEquals("Room not exists: 555", e.getMessage());
        }
    }

    @Test
    public void testManagerCheckInBookedRoom() {
        Hotel.addRoom(RoomType.ADVANCED, 101, 2);
        Hotel.rooms.get(0).setState(new BookedState());
        Manager manager = new Manager();
        PrintStream original = System.out;
        double cost;
        try {
            System.setOut(new PrintStream(new ByteArrayOutputStream(), true));
            cost = manager.checkIn(2, 101);
        } finally {
            System.setOut(original);
        }
        assertEquals(360.0, cost, 0.000001);
        assertTrue(Hotel.rooms.get(0).getState() instanceof CheckInState);
    }

    @Test
    public void testTransferPriceBasicValues() {
        Manager manager = new Manager();
        assertEquals("I", manager.transferPrice(1));
        assertEquals("IV", manager.transferPrice(4));
        assertEquals("IX", manager.transferPrice(9));
        assertEquals("LVIII", manager.transferPrice(58));
        assertEquals("MCMXCIV", manager.transferPrice(1994));
        assertEquals("MMMCMXCIX", manager.transferPrice(3999));
        assertEquals("", manager.transferPrice(0));
    }

    @Test
    public void testTransferPriceRounding() {
        Manager manager = new Manager();
        assertEquals("II", manager.transferPrice(1.5));
        assertEquals("III", manager.transferPrice(2.5));
        assertEquals("", manager.transferPrice(0.4));
        assertEquals("MCMXCVI", manager.transferPrice(1995.6));
    }

    @Test
    public void testTransferPriceOutOfRange() {
        Manager manager = new Manager();
        assertNull(manager.transferPrice(4000));
        assertNull(manager.transferPrice(-1));
        assertNull(manager.transferPrice(3999.6));
    }
}

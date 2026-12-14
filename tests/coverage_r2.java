package net.mooctest;

import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static org.junit.Assert.*;

public class ExpTest {

    private String sep = System.getProperty("line.separator");

    @Before
    public void setUp() {
        new Hotel();
    }

    private String captureOutput(Runnable action) {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outContent));
        try {
            action.run();
        } finally {
            System.setOut(originalOut);
        }
        return outContent.toString();
    }

    // ==================== Room 测试 ====================

    @Test
    public void testRoomDefaultConstructor() {
        Room room = new Room();
        assertTrue(room.getState() instanceof FreeTimeState);
        assertEquals(0, room.getRoomCode());
        assertNull(room.getType());
        assertEquals(0, room.getCapacity());
        assertEquals(0.0, room.getPrice(), 0.001);
    }

    @Test
    public void testRoomParameterizedConstructorValid() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        assertEquals(101, room.getRoomCode());
        assertEquals("Standard Room", room.getType());
        assertEquals(2, room.getCapacity());
        assertEquals(100.0, room.getPrice(), 0.001);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testSetRoomCodeValid() {
        Room room = new Room();
        room.setRoomCode(101);
        assertEquals(101, room.getRoomCode());
        room.setRoomCode(999);
        assertEquals(999, room.getRoomCode());
    }

    @Test
    public void testSetRoomCodeInvalidTooSmall() {
        Room room = new Room();
        try {
            room.setRoomCode(100);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Illegal RoomCode: 100", e.getMessage());
        }
    }

    @Test
    public void testSetRoomCodeInvalidTooLarge() {
        Room room = new Room();
        try {
            room.setRoomCode(1000);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Illegal RoomCode: 1000", e.getMessage());
        }
    }

    @Test
    public void testSetRoomCodeInvalidContains00() {
        Room room = new Room();
        try {
            room.setRoomCode(200);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Illegal RoomCode: 200", e.getMessage());
        }
    }

    @Test
    public void testSetRoomCodeInvalidNegative() {
        Room room = new Room();
        try {
            room.setRoomCode(-1);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Illegal RoomCode: -1", e.getMessage());
        }
    }

    @Test
    public void testSetTypeValid() {
        Room room = new Room();
        room.setType("Standard Room");
        assertEquals("Standard Room", room.getType());
        room.setType("Advanced Room");
        assertEquals("Advanced Room", room.getType());
        room.setType("Deluxe Room");
        assertEquals("Deluxe Room", room.getType());
    }

    @Test
    public void testSetTypeInvalidNull() {
        Room room = new Room();
        try {
            room.setType(null);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Type not exists: null", e.getMessage());
        }
    }

    @Test
    public void testSetTypeInvalidEmpty() {
        Room room = new Room();
        try {
            room.setType("");
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Type not exists: ", e.getMessage());
        }
    }

    @Test
    public void testSetTypeInvalidRandom() {
        Room room = new Room();
        try {
            room.setType("Invalid");
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Type not exists: Invalid", e.getMessage());
        }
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
    public void testSetCapacityInvalidZero() {
        Room room = new Room();
        try {
            room.setCapacity(0);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Capacity should between 0~10.", e.getMessage());
        }
    }

    @Test
    public void testSetCapacityInvalidEleven() {
        Room room = new Room();
        try {
            room.setCapacity(11);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Capacity should between 0~10.", e.getMessage());
        }
    }

    @Test
    public void testSetCapacityInvalidNegative() {
        Room room = new Room();
        try {
            room.setCapacity(-1);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Capacity should between 0~10.", e.getMessage());
        }
    }

    @Test
    public void testSetPriceValid() {
        Room room = new Room();
        room.setPrice(100.0);
        assertEquals(100.0, room.getPrice(), 0.001);
        room.setPrice(100.1);
        assertEquals(100.1, room.getPrice(), 0.001);
        room.setPrice(100.12);
        assertEquals(100.12, room.getPrice(), 0.001);
        room.setPrice(0.01);
        assertEquals(0.01, room.getPrice(), 0.001);
    }

    @Test
    public void testSetPriceInvalidZero() {
        Room room = new Room();
        try {
            room.setPrice(0.0);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Price cannot less than zero: 0.0", e.getMessage());
        }
    }

    @Test
    public void testSetPriceInvalidNegative() {
        Room room = new Room();
        try {
            room.setPrice(-1.0);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Price cannot less than zero: -1.0", e.getMessage());
        }
    }

    @Test
    public void testSetPriceInvalidTooManyDecimals() {
        Room room = new Room();
        try {
            room.setPrice(100.123);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Price length is wrong: 100.123", e.getMessage());
        }
    }

    @Test
    public void testSetPriceInvalidSmallDecimal() {
        Room room = new Room();
        try {
            room.setPrice(0.001);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Price length is wrong: 0.001", e.getMessage());
        }
    }

    @Test
    public void testBookFromFree() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        String output = captureOutput(() -> room.book());
        String expected = "Operation: Book Room" + sep
                + "Room: 101" + sep
                + "Result: Success" + sep;
        assertEquals(expected, output);
        assertTrue(room.getState() instanceof BookedState);
    }

    @Test
    public void testUnsubscribeFromFree() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        try {
            room.unsubscribe();
            fail("Expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertEquals("Cannot unsubscribe under current state, RoomState: Free", e.getMessage());
        }
    }

    @Test
    public void testCheckInFromFree() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        String output = captureOutput(() -> room.checkIn());
        String expected = "Operation: Check In" + sep
                + "Room: 101" + sep
                + "Result: Success" + sep;
        assertEquals(expected, output);
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void testCheckOutFromFree() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        try {
            room.checkOut();
            fail("Expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertEquals("Cannot check out under current state, RoomState: Free", e.getMessage());
        }
    }

    @Test
    public void testBookFromBooked() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        room.book();
        try {
            room.book();
            fail("Expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertEquals("Cannot book under current state, RoomState: Booked", e.getMessage());
        }
    }

    @Test
    public void testUnsubscribeFromBooked() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        room.book();
        String output = captureOutput(() -> room.unsubscribe());
        String expected = "Operation: Unsubscribe" + sep
                + "Room: 101" + sep
                + "Result: Success" + sep;
        assertEquals(expected, output);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testCheckInFromBooked() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        room.book();
        String output = captureOutput(() -> room.checkIn());
        String expected = "Operation: Check In" + sep
                + "Room: 101" + sep
                + "Result: Success" + sep;
        assertEquals(expected, output);
        assertTrue(room.getState() instanceof CheckInState);
    }

    @Test
    public void testCheckOutFromBooked() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        room.book();
        try {
            room.checkOut();
            fail("Expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertEquals("Cannot check out under current state, RoomState: Booked", e.getMessage());
        }
    }

    @Test
    public void testBookFromCheckIn() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        room.checkIn();
        try {
            room.book();
            fail("Expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertEquals("Cannot book under current state, RoomState: CheckIn", e.getMessage());
        }
    }

    @Test
    public void testUnsubscribeFromCheckIn() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        room.checkIn();
        try {
            room.unsubscribe();
            fail("Expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertEquals("Cannot unsubscribe under current state, RoomState: CheckIn", e.getMessage());
        }
    }

    @Test
    public void testCheckInFromCheckIn() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        room.checkIn();
        try {
            room.checkIn();
            fail("Expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertEquals("Cannot check in under current state, RoomState: CheckIn", e.getMessage());
        }
    }

    @Test
    public void testCheckOutFromCheckIn() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        room.checkIn();
        String output = captureOutput(() -> room.checkOut());
        String expected = "Operation: Check Out" + sep
                + "Room: 101" + sep
                + "Result: Success" + sep;
        assertEquals(expected, output);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testRoomToString() {
        Room room = new Room(101, "Standard Room", 2, 100.0);
        String expected = "RoomCode: 101" + sep
                + "RoomType: Standard Room" + sep
                + "Capacity: 2" + sep
                + "RoomState: Free" + sep
                + "Price: 100.0" + sep;
        assertEquals(expected, room.toString());
    }

    // ==================== Hotel 测试 ====================

    @Test
    public void testQueryRoomExist() {
        Hotel.addRoom("Standard Room", 101, 2);
        String output = captureOutput(() -> Hotel.queryRoom(101));
        Room room = Hotel.rooms.get(0);
        assertEquals(room.toString(), output);
    }

    @Test
    public void testQueryRoomNotExist() {
        try {
            Hotel.queryRoom(999);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Room not exist: 999", e.getMessage());
        }
    }

    @Test
    public void testPrintAllRoomsInfo() {
        Hotel.addRoom("Standard Room", 101, 2); // Free, Standard, price=120
        Hotel.addRoom("Advanced Room", 102, 2); // Free, Advanced, price=180
        Hotel.addRoom("Deluxe Room", 103, 2);   // Free, Deluxe, price=240
        Hotel.addRoom("Standard Room", 201, 1); // price=100
        Hotel.addRoom("Advanced Room", 202, 1); // price=150
        Hotel.rooms.get(3).book();  // Booked
        Hotel.rooms.get(4).checkIn(); // CheckIn

        Room room101 = Hotel.rooms.get(0);
        Room room102 = Hotel.rooms.get(1);
        Room room103 = Hotel.rooms.get(2);
        Room room201 = Hotel.rooms.get(3);
        Room room202 = Hotel.rooms.get(4);

        String output = captureOutput(() -> Hotel.printAllRoomsInfo());
        // 根据 getValue 降序：room102 (Free, Advanced) > room103 (Free, Deluxe) > room101 (Free, Standard) > room202 (CheckIn, Advanced) > room201 (Booked, Standard)
        String expected = room102.toString() + room103.toString() + room101.toString()
                + room202.toString() + room201.toString();
        assertEquals(expected, output);
    }

    @Test
    public void testGetFreeRooms() {
        Hotel.addRoom("Standard Room", 101, 2); // Free, Standard, price=120
        Hotel.addRoom("Advanced Room", 102, 2); // Free, Advanced, price=180
        Hotel.addRoom("Deluxe Room", 103, 2);   // Free, Deluxe, price=240
        Hotel.addRoom("Standard Room", 201, 1); // price=100
        Hotel.addRoom("Advanced Room", 202, 1); // price=150
        Hotel.rooms.get(3).book(); // 非空闲，不应出现在结果中

        List<Room> freeRooms = Hotel.getFreeRooms();
        // getValue2 降序：Deluxe(103) > Advanced(102) > Advanced(202) > Standard(101)
        assertEquals(4, freeRooms.size());
        assertEquals(103, freeRooms.get(0).getRoomCode());
        assertEquals(102, freeRooms.get(1).getRoomCode());
        assertEquals(202, freeRooms.get(2).getRoomCode());
        assertEquals(101, freeRooms.get(3).getRoomCode());
    }

    @Test
    public void testAddRoomStandard() {
        Hotel.addRoom("Standard Room", 101, 2);
        assertEquals(1, Hotel.rooms.size());
        Room room = Hotel.rooms.get(0);
        assertEquals(101, room.getRoomCode());
        assertEquals("Standard Room", room.getType());
        assertEquals(2, room.getCapacity());
        assertEquals(120.0, room.getPrice(), 0.001);
        assertTrue(room.getState() instanceof FreeTimeState);
    }

    @Test
    public void testAddRoomAdvanced() {
        Hotel.addRoom("Advanced Room", 102, 2);
        Room room = Hotel.rooms.get(0);
        assertEquals(180.0, room.getPrice(), 0.001);
    }

    @Test
    public void testAddRoomDeluxe() {
        Hotel.addRoom("Deluxe Room", 103, 2);
        Room room = Hotel.rooms.get(0);
        assertEquals(240.0, room.getPrice(), 0.001);
    }

    @Test
    public void testAddRoomCapacityFour() {
        Hotel.addRoom("Standard Room", 101, 4);
        Room room = Hotel.rooms.get(0);
        assertEquals(160.0, room.getPrice(), 0.001);
    }

    @Test
    public void testAddRoomDuplicate() {
        Hotel.addRoom("Standard Room", 101, 2);
        try {
            Hotel.addRoom("Standard Room", 101, 2);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Room Exist:101", e.getMessage());
        }
    }

    @Test
    public void testAddRoomInvalidType() {
        try {
            Hotel.addRoom("Invalid", 101, 2);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Type not exists: Invalid", e.getMessage());
        }
    }

    @Test
    public void testAddRoomInvalidCapacityZero() {
        try {
            Hotel.addRoom("Standard Room", 101, 0);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Capacity should between 0~10.", e.getMessage());
        }
    }

    @Test
    public void testAddRoomInvalidCapacityEleven() {
        try {
            Hotel.addRoom("Standard Room", 101, 11);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Capacity should between 0~10.", e.getMessage());
        }
    }

    @Test
    public void testRemoveRoomFromListExist() {
        Hotel.addRoom("Standard Room", 101, 2);
        assertEquals(1, Hotel.rooms.size());
        Hotel.removeRoomFromList(101);
        assertEquals(0, Hotel.rooms.size());
    }

    @Test
    public void testRemoveRoomFromListNotExist() {
        try {
            Hotel.removeRoomFromList(999);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Room not Exist:999", e.getMessage());
        }
    }

    @Test
    public void testRemoveRoomFromListNotFree() {
        Hotel.addRoom("Standard Room", 101, 2);
        Hotel.rooms.get(0).book(); // 进入 Booked 状态
        Hotel.removeRoomFromList(101);
        assertEquals(0, Hotel.rooms.size());
    }

    @Test
    public void testHotelConstructorResetsRooms() {
        Hotel.addRoom("Standard Room", 101, 2);
        assertEquals(1, Hotel.rooms.size());
        new Hotel();
        assertEquals(0, Hotel.rooms.size());
    }

    // ==================== Manager 测试 ====================

    @Test
    public void testCheckInRoomNotExist() {
        Manager manager = new Manager();
        try {
            manager.checkIn(1, 999);
            fail("Expected NullPointerException");
        } catch (NullPointerException e) {
            assertEquals("Room not exists: 999", e.getMessage());
        }
    }

    @Test
    public void testCheckInDaysGreaterThan7() {
        Hotel.addRoom("Standard Room", 101, 1); // price=100
        Manager manager = new Manager();
        double result = manager.checkIn(8, 101);
        assertEquals(100.0 * 8 * 0.8, result, 0.001);
        assertTrue(Hotel.rooms.get(0).getState() instanceof CheckInState);
    }

    @Test
    public void testCheckInDaysEquals4() {
        Hotel.addRoom("Standard Room", 101, 1);
        Manager manager = new Manager();
        double result = manager.checkIn(4, 101);
        assertEquals(100.0 * 4 * 0.9, result, 0.001);
    }

    @Test
    public void testCheckInDaysBetween1And3() {
        Hotel.addRoom("Standard Room", 101, 1);
        Manager manager = new Manager();
        double result = manager.checkIn(1, 101);
        assertEquals(100.0, result, 0.001);
    }

    @Test
    public void testCheckInDaysThree() {
        Hotel.addRoom("Standard Room", 101, 1);
        Manager manager = new Manager();
        double result = manager.checkIn(3, 101);
        assertEquals(100.0 * 3, result, 0.001);
    }

    @Test
    public void testCheckInDaysZero() {
        Hotel.addRoom("Standard Room", 101, 1);
        Manager manager = new Manager();
        try {
            manager.checkIn(0, 101);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Days should larger than zero.", e.getMessage());
        }
    }

    @Test
    public void testCheckInDaysNegative() {
        Hotel.addRoom("Standard Room", 101, 1);
        Manager manager = new Manager();
        try {
            manager.checkIn(-1, 101);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Days should larger than zero.", e.getMessage());
        }
    }

    @Test
    public void testCheckInFromInvalidState() {
        Hotel.addRoom("Standard Room", 101, 1);
        Hotel.rooms.get(0).checkIn(); // 变为 CheckInState
        Manager manager = new Manager();
        try {
            manager.checkIn(1, 101);
            fail("Expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertEquals("Cannot check in under current state, RoomState: CheckIn", e.getMessage());
        }
    }

    @Test
    public void testTransferPriceZero() {
        Manager manager = new Manager();
        assertEquals("", manager.transferPrice(0.0));
    }

    @Test
    public void testTransferPriceOne() {
        Manager manager = new Manager();
        assertEquals("I", manager.transferPrice(1.0));
    }

    @Test
    public void testTransferPriceFour() {
        Manager manager = new Manager();
        assertEquals("IV", manager.transferPrice(4.0));
    }

    @Test
    public void testTransferPriceNine() {
        Manager manager = new Manager();
        assertEquals("IX", manager.transferPrice(9.0));
    }

    @Test
    public void testTransferPriceForty() {
        Manager manager = new Manager();
        assertEquals("XL", manager.transferPrice(40.0));
    }

    @Test
    public void testTransferPriceNinety() {
        Manager manager = new Manager();
        assertEquals("XC", manager.transferPrice(90.0));
    }

    @Test
    public void testTransferPriceFourHundred() {
        Manager manager = new Manager();
        assertEquals("CD", manager.transferPrice(400.0));
    }

    @Test
    public void testTransferPriceNineHundred() {
        Manager manager = new Manager();
        assertEquals("CM", manager.transferPrice(900.0));
    }

    @Test
    public void testTransferPriceOneThousand() {
        Manager manager = new Manager();
        assertEquals("M", manager.transferPrice(1000.0));
    }

    @Test
    public void testTransferPriceMaxValid() {
        Manager manager = new Manager();
        assertEquals("MMMCMXCIX", manager.transferPrice(3999.0));
    }

    @Test
    public void testTransferPriceTooLarge() {
        Manager manager = new Manager();
        assertNull(manager.transferPrice(4000.0));
    }

    @Test
    public void testTransferPriceNegative() {
        Manager manager = new Manager();
        assertNull(manager.transferPrice(-1.0));
    }

    @Test
    public void testTransferPriceRoundingUp() {
        Manager manager = new Manager();
        assertEquals("IV", manager.transferPrice(3.6));
    }

    @Test
    public void testTransferPriceRoundingDown() {
        Manager manager = new Manager();
        assertEquals("III", manager.transferPrice(3.4));
    }

    @Test
    public void testTransferPriceComplex() {
        Manager manager = new Manager();
        assertEquals("MCMXCIV", manager.transferPrice(1994.0));
    }
}

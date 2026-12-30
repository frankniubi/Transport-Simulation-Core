package org.mtr.core.data;

import com.google.gson.JsonObject;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.junit.jupiter.api.Test;
import org.mtr.core.serializer.JsonReader;
import org.mtr.core.serializer.JsonWriter;
import org.mtr.core.simulation.Simulator;
import org.mtr.core.tool.Angle;
import org.mtr.core.tool.EnumHelper;
import org.mtr.core.tool.Utilities;

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

public final class BusTransportModeTests {

	@Test
	public void testBusEnumPropertiesAndOrdinalStability() {
		assertEquals(0, TransportMode.TRAIN.ordinal());
		assertEquals(1, TransportMode.BOAT.ordinal());
		assertEquals(2, TransportMode.CABLE_CAR.ordinal());
		assertEquals(3, TransportMode.AIRPLANE.ordinal());
		assertEquals(4, TransportMode.BUS.ordinal());
		assertEquals(5, TransportMode.values().length);

		assertEquals(1, TransportMode.BUS.maxLength);
		assertFalse(TransportMode.BUS.continuousMovement);
		assertTrue(TransportMode.BUS.hasPitchAscending);
		assertTrue(TransportMode.BUS.hasPitchDescending);
		assertTrue(TransportMode.BUS.hasRouteTypeVariation);
		assertEquals(8, TransportMode.BUS.stoppingSpace);
		assertEquals(20L, TransportMode.BUS.defaultSpeedKilometersPerHour);
		assertEquals(Utilities.kilometersPerHourToMetersPerMillisecond(20), TransportMode.BUS.defaultSpeedMetersPerMillisecond, 1e-12);
		assertEquals(TransportMode.BUS, EnumHelper.valueOf(TransportMode.TRAIN, "BUS"));
	}

	@Test
	public void testBusRouteTypeKeysAndGtfsType() {
		final Simulator simulator = new Simulator("test", new String[]{"test"}, Paths.get("build/test-data-bus-route"), false);
		final Route route = new Route(TransportMode.BUS, simulator);
		route.setName("Bus 101");
		route.setRouteNumber("101");

		route.setRouteType(RouteType.NORMAL);
		assertEquals("bus_normal", route.getRouteTypeKey());
		assertEquals(3L, Utilities.getJsonObjectFromData(route.getOBARouteElement()).get("type").getAsLong());

		route.setRouteType(RouteType.LIGHT_RAIL);
		assertEquals("bus_light_rail", route.getRouteTypeKey());
		assertEquals(3L, Utilities.getJsonObjectFromData(route.getOBARouteElement()).get("type").getAsLong());

		route.setRouteType(RouteType.HIGH_SPEED);
		assertEquals("bus_high_speed", route.getRouteTypeKey());
		assertEquals(3L, Utilities.getJsonObjectFromData(route.getOBARouteElement()).get("type").getAsLong());
	}

	@Test
	public void testBusModeIsolationAndSerializationRoundTrip() {
		final Simulator simulator = new Simulator("test", new String[]{"test"}, Paths.get("build/test-data-bus-sim"), false);

		final Station station = new Station(simulator);
		station.setName("Central Hub");
		station.setCorners(new Position(-50, -50, -50), new Position(50, 128, 50));

		final Platform busPlatform = new Platform(new Position(0, 64, 0), new Position(12, 64, 0), TransportMode.BUS, simulator);
		busPlatform.setName("B1");
		final Platform trainPlatform = new Platform(new Position(0, 50, 0), new Position(30, 50, 0), TransportMode.TRAIN, simulator);
		trainPlatform.setName("1");

		final Depot busDepot = new Depot(TransportMode.BUS, simulator);
		busDepot.setName("Bus Yard");
		busDepot.setCorners(new Position(100, 0, 0), new Position(160, 128, 60));

		final Depot trainDepot = new Depot(TransportMode.TRAIN, simulator);
		trainDepot.setName("Rail Yard");
		trainDepot.setCorners(new Position(100, 0, 0), new Position(160, 128, 60));

		final Siding busSiding = new Siding(new Position(110, 64, 10), new Position(125, 64, 10), 15, TransportMode.BUS, simulator);
		busSiding.setName("Bay 1");
		final ObjectArrayList<VehicleCar> cars = new ObjectArrayList<>();
		cars.add(new VehicleCar("yutong_zk6108", 11, 2.6, 50, -2.974, 2.305, 0, 0));
		cars.add(new VehicleCar("yutong_zk6108", 11, 2.6, 50, -2.974, 2.305, 0, 0));
		busSiding.setVehicleCars(cars);
		assertEquals(1, busSiding.getVehicleCars().size(), "Bus siding maxLength should cap consist to 1 bus");

		final Rail busRail = Rail.newPlatformRail(
				new Position(0, 64, 0), Angle.E,
				new Position(12, 64, 0), Angle.W,
				Rail.Shape.QUADRATIC, 0, 0,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
				new ObjectArrayList<>(), TransportMode.BUS
		);
		final Rail trainRail = Rail.newPlatformRail(
				new Position(0, 50, 0), Angle.E,
				new Position(30, 50, 0), Angle.W,
				Rail.Shape.QUADRATIC, 0, 0,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
				new ObjectArrayList<>(), TransportMode.TRAIN
		);
		final Rail busSidingRail = Rail.newSidingRail(
				new Position(110, 64, 10), Angle.E,
				new Position(125, 64, 10), Angle.W,
				Rail.Shape.QUADRATIC, 0, 0,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
				new ObjectArrayList<>(), TransportMode.BUS
		);
		assertEquals(TransportMode.BUS, busRail.getTransportMode());
		assertEquals(TransportMode.BUS, busSidingRail.getTransportMode());

		// Stations accept platforms of every transport mode; depots/routes isolate by transportMode
		assertTrue(station.isTransportMode(TransportMode.BUS));
		assertTrue(station.isTransportMode(busPlatform));
		assertTrue(station.isTransportMode(trainPlatform));
		assertTrue(busDepot.isTransportMode(TransportMode.BUS));
		assertFalse(busDepot.isTransportMode(TransportMode.TRAIN));
		assertTrue(busDepot.isTransportMode(busSiding));
		assertFalse(trainDepot.isTransportMode(busSiding));

		simulator.stations.add(station);
		simulator.platforms.add(busPlatform);
		simulator.platforms.add(trainPlatform);
		simulator.depots.add(busDepot);
		simulator.depots.add(trainDepot);
		simulator.sidings.add(busSiding);
		simulator.rails.add(busRail);
		simulator.rails.add(trainRail);
		simulator.rails.add(busSidingRail);
		simulator.sync();

		assertEquals(busDepot, busSiding.area, "Bus siding must bind to overlapping Bus depot, not Train depot");
		assertEquals(station, busPlatform.area);
		assertEquals(station, trainPlatform.area);

		// JSON serialization round-trip preserves TransportMode.BUS
		final JsonObject depotJson = new JsonObject();
		busDepot.serializeData(new JsonWriter(depotJson));
		final Depot roundTrippedDepot = new Depot(new JsonReader(depotJson), simulator);
		assertEquals(TransportMode.BUS, roundTrippedDepot.getTransportMode());

		final JsonObject railJson = new JsonObject();
		busRail.serializeData(new JsonWriter(railJson));
		final Rail roundTrippedRail = new Rail(new JsonReader(railJson));
		assertEquals(TransportMode.BUS, roundTrippedRail.getTransportMode());
	}
}

package com.rfz.appflotal.di.repositories

import com.rfz.appflotal.data.repository.UserPreferencesRepository
import com.rfz.appflotal.data.repository.UserPreferencesRepositoryImpl
import com.rfz.appflotal.data.repository.assembly.AssemblyTireRepository
import com.rfz.appflotal.data.repository.assembly.AssemblyTireRepositoryImpl
import com.rfz.appflotal.data.repository.fcmessaging.AppUpdateMessageRepository
import com.rfz.appflotal.data.repository.fcmessaging.AppUpdateMessageRepositoryImpl
import com.rfz.appflotal.data.repository.monitor.DiagramaMonitorRepository
import com.rfz.appflotal.data.repository.tire.InventarioLlantasRepository
import com.rfz.appflotal.data.repository.tire.TireListRepository
import com.rfz.appflotal.data.repository.monitor.DiagramaMonitorRepositoryImpl
import com.rfz.appflotal.data.repository.fueling.FuelingRepository
import com.rfz.appflotal.data.repository.fueling.FuelingRepositoryImpl
import com.rfz.appflotal.data.repository.fueling.ReporteCargasRepository
import com.rfz.appflotal.data.repository.fueling.ReporteCargasRepositoryImpl
import com.rfz.appflotal.data.repository.report.DescargaReportesMensualesRepository
import com.rfz.appflotal.data.repository.report.DescargaReportesMensualesRepositoryImpl
import com.rfz.appflotal.data.repository.repair.RepairRepository
import com.rfz.appflotal.data.repository.repair.RepairRepositoryImpl
import com.rfz.appflotal.data.repository.tire.TireRepository
import com.rfz.appflotal.data.repository.tire.TireRepositoryImpl
import com.rfz.appflotal.data.repository.vehicle.VehicleRepository
import com.rfz.appflotal.data.repository.vehicle.VehicleRepositoryImpl
import com.rfz.appflotal.data.repository.weather.WeatherRepository
import com.rfz.appflotal.data.repository.weather.WeatherRepositoryImpl
import com.rfz.appflotal.data.repository.services.ServicesRepository
import com.rfz.appflotal.data.repository.services.ServicesRepositoryImp
import com.rfz.appflotal.data.repository.sincronizacion.ColaSincronizacionRepository
import com.rfz.appflotal.data.repository.sincronizacion.ColaSincronizacionRepositoryImpl
import com.rfz.appflotal.data.repository.sincronizacion.OperacionesLlantaRepository
import com.rfz.appflotal.data.repository.sincronizacion.OperacionesLlantaRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DiRepository {

    @Binds
    @Singleton
    abstract fun provideAssemblyTire(impl: AssemblyTireRepositoryImpl): AssemblyTireRepository

    @Binds
    @Singleton
    abstract fun bindVehicleRepository(impl: VehicleRepositoryImpl): VehicleRepository

    @Binds
    @Singleton
    abstract fun bindTireRepository(impl: TireRepositoryImpl): TireRepository

    @Binds
    @Singleton
    abstract fun bindRepairRepository(impl: RepairRepositoryImpl): RepairRepository

    @Binds
    @Singleton
    abstract fun bindRepositoryFscMessaging(impl: AppUpdateMessageRepositoryImpl): AppUpdateMessageRepository

    @Binds
    @Singleton
    abstract fun bindRepositoryUserPreferences(impl: UserPreferencesRepositoryImpl): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindWeatherRepository(impl: WeatherRepositoryImpl): WeatherRepository

    @Binds
    @Singleton
    abstract fun bindServicesRepository(impl: ServicesRepositoryImp): ServicesRepository

    @Binds
    @Singleton
    abstract fun bindFuelingRepository(impl: FuelingRepositoryImpl): FuelingRepository

    @Binds
    @Singleton
    abstract fun bindReporteCargasRepository(impl: ReporteCargasRepositoryImpl): ReporteCargasRepository

    @Binds
    @Singleton
    abstract fun bindDescargaReportesMensualesRepository(
        impl: DescargaReportesMensualesRepositoryImpl
    ): DescargaReportesMensualesRepository

    @Binds
    @Singleton
    abstract fun bindOperacionesLlantaRepository(
        impl: OperacionesLlantaRepositoryImpl
    ): OperacionesLlantaRepository

    @Binds
    @Singleton
    abstract fun bindInventarioLlantasRepository(
        impl: TireListRepository
    ): InventarioLlantasRepository

    @Binds
    @Singleton
    abstract fun bindDiagramaMonitorRepository(
        impl: DiagramaMonitorRepositoryImpl
    ): DiagramaMonitorRepository

    @Binds
    @Singleton
    abstract fun bindColaSincronizacionRepository(
        impl: ColaSincronizacionRepositoryImpl
    ): ColaSincronizacionRepository
}
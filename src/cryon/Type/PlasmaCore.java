package cryon.Type;

import arc.math.Mathf;
import arc.util.io.Reads;
import arc.util.io.Writes;

/** D-T plasma, separate from LiquidModule. Temperatures are gameplay keV, time is seconds. */
public class PlasmaCore {
    public static final float capacity = 20f;
    public float deuterium, tritium, helium, temperature, density, confinementTime;
    public float current, magneticField, fusionPower, wallHeat;
    public boolean quenched;

    public float amount(){ return deuterium + tritium + helium; }
    public float energy(){ return amount() * temperature; }
    public float ashFraction(){ return amount() > 0f ? helium / amount() : 0f; }
    public float lawson(){ return density * temperature * confinementTime; }
    public void refresh(){ density = (deuterium + tritium) / capacity; }

    public float inject(boolean isDeuterium, float requested){
        float added = Math.min(Math.max(0f, requested), Math.max(0f, capacity - amount()));
        float energy = energy();
        if(isDeuterium) deuterium += added; else tritium += added;
        // Cold injected gas dilutes the plasma and requires external heating.
        temperature = amount() > 0f ? (energy + added * 0.05f) / amount() : 0f;
        refresh();
        return added;
    }

    public void addEnergy(float energy){
        if(amount() > 0.0001f) temperature += Math.max(0f, energy) / amount();
    }

    public static float reactivity(float temperature){
        if(temperature < 1f) return 0f;
        float theta = temperature / 15f;
        return theta * theta * (float)Math.exp(2f * (1f - theta));
    }

    public static float power(float temperature, float density, float tau, float mix, float ash){
        return 240f * density * density * Mathf.clamp(mix) * reactivity(temperature)
                * tau / (tau + 1f) * (1f - Mathf.clamp(ash)) * (1f - Mathf.clamp(ash));
    }

    public void advance(float seconds, boolean closed, float tf, float pf, float cs){
        refresh();
        // CS builds loop current only in a closed torus; current decays after power loss.
        current = Mathf.clamp(current + seconds * ((closed ? cs : 0f) * (1f - current) * 0.6f - current * 0.08f));
        magneticField = 0.2f + tf + 0.4f * pf;
        confinementTime = closed ? 0.08f + 2.5f * magneticField * magneticField
                * (0.2f + 0.8f * current) * (0.35f + 0.65f * pf) / (1f + density * density) : 0.03f;
        quenched = (!closed || confinementTime < 0.15f) && temperature > 5f && amount() > 0.1f;
        fusionPower = 0f;
        if(amount() <= 0.0001f){ temperature = density = 0f; return; }

        float fuel = deuterium + tritium;
        float mix = fuel > 0f ? 4f * deuterium * tritium / (fuel * fuel) : 0f;
        float desiredPower = closed ? power(temperature, density, confinementTime, mix, ashFraction()) : 0f;
        // One unit of each isotope yields two plasma units of helium and 6000 heat units.
        float burned = Math.min(Math.min(deuterium, tritium), desiredPower * seconds / 6000f);
        deuterium -= burned; tritium -= burned; helium += 2f * burned;
        fusionPower = seconds > 0f ? burned * 6000f / seconds : 0f;
        addEnergy(fusionPower * 0.2f * seconds);
        wallHeat += fusionPower * 0.8f * seconds;

        float radiated = Math.min(energy(), energy() * (0.04f + 0.2f * ashFraction()) * seconds);
        temperature -= radiated / amount();
        wallHeat += radiated;
        float escaped = 1f - (float)Math.exp(-seconds / confinementTime);
        wallHeat += energy() * escaped * (quenched ? 0.6f : 0.1f);
        deuterium *= 1f - escaped; tritium *= 1f - escaped; helium *= 1f - escaped;
        if(temperature > 100f){ wallHeat += amount() * (temperature - 100f); temperature = 100f; }
        if(amount() < 0.0001f){ deuterium = tritium = helium = temperature = 0f; }
        refresh();
    }

    public void write(Writes write){
        write.f(deuterium); write.f(tritium); write.f(helium); write.f(temperature);
        write.f(current); write.f(wallHeat);
    }

    private static float safe(float value, float max){
        return Float.isFinite(value) ? Mathf.clamp(value, 0f, max) : 0f;
    }

    public void read(Reads read){
        deuterium = safe(read.f(), capacity); tritium = safe(read.f(), capacity); helium = safe(read.f(), capacity);
        float scale = Math.min(1f, capacity / Math.max(0.0001f, amount()));
        deuterium *= scale; tritium *= scale; helium *= scale;
        temperature = safe(read.f(), 100f); current = safe(read.f(), 1f); wallHeat = safe(read.f(), 10000f);
        refresh();
    }
}
